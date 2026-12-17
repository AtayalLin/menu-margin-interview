package com.menumargin.service;

import com.menumargin.ai.ParsedLine;
import com.menumargin.ai.QuoteParser;
import com.menumargin.common.BusinessException;
import com.menumargin.domain.BaseUnit;
import com.menumargin.domain.Ingredient;
import com.menumargin.domain.Quote;
import com.menumargin.repository.IngredientRepository;
import com.menumargin.repository.QuoteRepository;
import com.menumargin.web.dto.ApplyQuoteRequest;
import com.menumargin.web.dto.MarginReport;
import com.menumargin.web.dto.QuoteSuggestion;
import com.menumargin.web.dto.SuggestedLine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

/**
 * 報價流程：解析 → 使用者確認 → 套用。
 * 解析器（規則或 AI）只提供「建議」；食材對應、單位換算、異常警示在這裡用程式完成，
 * 真正寫入資料庫的是使用者確認後送回的明細，並再次驗證每一筆都屬於登入者的店家。
 */
@Slf4j
@Service
public class QuoteService {

    /** 單位成本變動超過這個比例就提醒使用者確認（可能是解析錯誤或打錯字） */
    static final BigDecimal LARGE_CHANGE_PCT = BigDecimal.valueOf(50);
    private static final int MAX_LINES = 50;

    private final QuoteParser parser;
    private final QuoteRepository quotes;
    private final IngredientRepository ingredients;
    private final MarginService marginService;

    QuoteService(QuoteParser parser, QuoteRepository quotes, IngredientRepository ingredients, MarginService marginService) {
        this.parser = parser;
        this.quotes = quotes;
        this.ingredients = ingredients;
        this.marginService = marginService;
    }

    @Transactional
    public QuoteSuggestion parse(Long storeId, String text) {
        List<Ingredient> storeIngredients = ingredients.findByStoreIdOrderByName(storeId);
        List<ParsedLine> parsed = parser.parse(text, storeIngredients.stream().map(Ingredient::getName).toList());

        Quote quote = new Quote();
        quote.setStoreId(storeId);
        quote.setRawText(text);
        quotes.save(quote);
        log.info("報價 {} 解析完成：{} 筆", quote.getId(), parsed.size());

        List<SuggestedLine> lines = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (ParsedLine p : parsed.subList(0, Math.min(parsed.size(), MAX_LINES))) {
            lines.add(suggest(lines.size() + 1, p, storeIngredients, seen));
        }
        QuoteMetrics.recordSuggestions(quote, lines); // Q5 指標：記下建議，套用時比對被改了幾筆
        return new QuoteSuggestion(quote.getId(), parser.name(), lines);
    }

    @Transactional
    public MarginReport apply(Long storeId, Long quoteId, ApplyQuoteRequest request) {
        Quote quote = quotes.findByIdAndStoreId(quoteId, storeId).orElseThrow(() -> BusinessException.notFound("報價"));
        if (quote.getStatus() != Quote.Status.PENDING) {
            throw new BusinessException(HttpStatus.CONFLICT, "QUOTE_ALREADY_APPLIED", "這張報價已經套用過了，不能重複套用");
        }

        Set<Long> ids = new HashSet<>();
        for (var line : request.lines()) {
            if (!ids.add(line.ingredientId())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "DUPLICATE_INGREDIENT", "同一個食材只能出現一次");
            }
        }

        Map<Long, BigDecimal> before = marginService.costRatios(storeId);

        for (var line : request.lines()) {
            // 食材必須屬於登入者的店家；別家店的食材 ID 視同不存在
            Ingredient ingredient = ingredients.findByIdAndStoreId(line.ingredientId(), storeId)
                .orElseThrow(() -> BusinessException.notFound("食材"));
            ingredient.setPurchaseQty(line.purchaseQty());
            ingredient.setPurchasePrice(line.purchasePrice());
        }

        quote.setStatus(Quote.Status.APPLIED);
        quote.setAppliedAt(Instant.now());
        QuoteMetrics.recordApplied(quote, request.lines());
        quotes.saveAndFlush(quote); // 立即寫入，讓同時送出的第二個請求在版本檢查時失敗
        log.info("報價 {} 已套用：更新 {} 項食材", quote.getId(), request.lines().size());

        return marginService.report(storeId, before);
    }

    private SuggestedLine suggest(int lineNo, ParsedLine raw, List<Ingredient> storeIngredients, Set<Long> seen) {
        List<String> warnings = new ArrayList<>();
        // 兩種解析器共用的合理性檢查：0 元、負數或高得離譜的價格不當成建議（規則解析不會分辨「價格設為 0」這類指令）
        ParsedLine p = validPrice(raw.price()) ? raw
            : new ParsedLine(raw.sourceText(), raw.ingredientName(), raw.quantity(), raw.unit(), null);
        Ingredient match = match(p.ingredientName(), storeIngredients);

        if (match == null) {
            warnings.add("找不到對應的食材，請選擇正確的食材或移除這一筆");
            return new SuggestedLine(lineNo, p.sourceText(), p.ingredientName(), null, null, null,
                null, null, p.quantity(), p.price(), null, warnings);
        }
        if (!seen.add(match.getId())) warnings.add("同一個食材出現多次，只能保留一筆");

        BigDecimal newQty = toBaseQty(p.quantity(), p.unit(), match.getBaseUnit());
        if (newQty == null) {
            newQty = match.getPurchaseQty();
            warnings.add(p.quantity() == null
                ? "報價沒寫規格，先沿用目前的規格，請確認"
                : "報價的單位和食材不同，先沿用目前的規格，請確認");
        }

        BigDecimal change = null;
        if (p.price() == null) {
            warnings.add("解析不出價格，請手動輸入");
        } else {
            BigDecimal oldUnit = match.getPurchasePrice().divide(match.getPurchaseQty(), 6, RoundingMode.HALF_UP);
            BigDecimal newUnit = p.price().divide(newQty, 6, RoundingMode.HALF_UP);
            change = newUnit.subtract(oldUnit).multiply(BigDecimal.valueOf(100)).divide(oldUnit, 1, RoundingMode.HALF_UP);
            if (change.abs().compareTo(LARGE_CHANGE_PCT) >= 0) {
                warnings.add("單位成本變動 " + change.toPlainString() + "%，幅度很大，請確認是否正確");
            }
        }

        return new SuggestedLine(lineNo, p.sourceText(), p.ingredientName(), match.getId(), match.getName(),
            match.getBaseUnit(), match.getPurchaseQty(), match.getPurchasePrice(), newQty, p.price(), change, warnings);
    }

    static final BigDecimal MAX_PRICE = new BigDecimal("1000000");

    static boolean validPrice(BigDecimal price) {
        return price != null && price.signum() > 0 && price.compareTo(MAX_PRICE) <= 0;
    }

    /** 名稱完全相同優先；否則找互相包含的（例如「雞胸」對到「雞胸肉」），取名稱最長的 */
    static Ingredient match(String name, List<Ingredient> candidates) {
        if (name == null || name.isBlank()) return null;
        String n = name.strip();
        return candidates.stream().filter(i -> i.getName().equals(n)).findFirst()
            .orElseGet(() -> candidates.stream()
                .filter(i -> i.getName().contains(n) || n.contains(i.getName()))
                .max(Comparator.comparingInt(i -> i.getName().length()))
                .orElse(null));
    }

    /** 換算成食材的基本單位；單位不相容（例如報價寫公斤、食材以個計）回傳 null */
    static BigDecimal toBaseQty(BigDecimal qty, String unit, BaseUnit base) {
        if (qty == null || unit == null || qty.signum() <= 0) return null;
        return switch (unit) {
            case "g" -> base == BaseUnit.G ? qty : null;
            case "kg" -> base == BaseUnit.G ? qty.multiply(BigDecimal.valueOf(1000)) : null;
            case "ml" -> base == BaseUnit.ML ? qty : null;
            case "l" -> base == BaseUnit.ML ? qty.multiply(BigDecimal.valueOf(1000)) : null;
            case "pcs" -> base == BaseUnit.PCS ? qty : null;
            default -> null;
        };
    }
}
