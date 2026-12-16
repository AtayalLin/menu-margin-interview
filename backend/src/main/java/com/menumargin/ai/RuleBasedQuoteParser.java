package com.menumargin.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 規則解析（AI_MODE=mock，預設）：不呼叫外部服務，審閱者不需要金鑰也能操作完整流程。
 * 只處理常見寫法：「食材 規格 價格」，例如「雞胸肉 1公斤 185→210」「雞蛋一箱30顆 195」。
 * 寫法太自由的訊息辨識不出來時，會在確認畫面提示使用者手動修正。
 */
@Component
@ConditionalOnProperty(name = "app.ai.mode", havingValue = "mock", matchIfMissing = true)
public class RuleBasedQuoteParser implements QuoteParser {

    private static final Pattern SEGMENT_SPLIT = Pattern.compile("[、，,；;。：:\\n]+");
    private static final Pattern QTY = Pattern.compile(
        "(\\d+(?:\\.\\d+)?)\\s*(公斤|kg|公克|克|g|公升|l|毫升|ml|顆|個|片|入|包)", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final Pattern LEADING_NAME = Pattern.compile("^[\\p{IsHan}A-Za-z]+");

    private static final Map<String, String> UNIT = Map.ofEntries(
        Map.entry("公斤", "kg"), Map.entry("kg", "kg"), Map.entry("公克", "g"), Map.entry("克", "g"), Map.entry("g", "g"),
        Map.entry("公升", "l"), Map.entry("l", "l"), Map.entry("毫升", "ml"), Map.entry("ml", "ml"),
        Map.entry("顆", "pcs"), Map.entry("個", "pcs"), Map.entry("片", "pcs"), Map.entry("入", "pcs"), Map.entry("包", "pcs"));

    @Override
    public String name() {
        return "規則解析（示範模式）";
    }

    @Override
    public List<ParsedLine> parse(String text, List<String> knownIngredientNames) {
        List<ParsedLine> lines = new ArrayList<>();
        for (String raw : SEGMENT_SPLIT.split(text)) {
            String segment = raw.strip();
            if (segment.isEmpty() || !NUMBER.matcher(segment).find()) continue; // 沒有數字的句子（問候語等）略過

            BigDecimal qty = null;
            String unit = null;
            String rest = segment;
            Matcher q = QTY.matcher(segment);
            if (q.find()) {
                qty = new BigDecimal(q.group(1));
                unit = UNIT.get(q.group(2).toLowerCase(Locale.ROOT));
                rest = segment.substring(0, q.start()) + " " + segment.substring(q.end());
            }

            // 價格取剩下的最後一個數字：「185→210」取 210
            BigDecimal price = null;
            Matcher n = NUMBER.matcher(rest);
            while (n.find()) price = new BigDecimal(n.group());

            lines.add(new ParsedLine(segment, ingredientName(segment, knownIngredientNames), qty, unit, price));
        }
        return lines;
    }

    /** 優先找已知食材名稱（取最長的，避免「雞」比「雞胸肉」先配對）；找不到就取開頭的文字 */
    private static String ingredientName(String segment, List<String> known) {
        return known.stream()
            .filter(segment::contains)
            .max(Comparator.comparingInt(String::length))
            .orElseGet(() -> {
                Matcher m = LEADING_NAME.matcher(segment);
                return m.find() ? m.group() : null;
            });
    }
}
