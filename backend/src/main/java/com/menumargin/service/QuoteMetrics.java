package com.menumargin.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.menumargin.domain.Quote;
import com.menumargin.web.dto.ApplyQuoteRequest.ConfirmedLine;
import com.menumargin.web.dto.SuggestedLine;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Q5 驗證計畫的指標：解析出幾筆、套用幾筆、其中幾筆被使用者改過。
 * 解析時記下建議，套用時逐筆比對使用者送出的食材、數量、價格；只要有一項不同就算「修正」。
 * 指標只影響統計，不影響套用本身：比對失敗（例如舊報價沒有記錄建議）時只是不寫指標。
 */
final class QuoteMetrics {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int MAX_JSON_LENGTH = 8000; // 與 quote.suggested_lines 欄位長度一致

    /** 解析當下的建議，只留比對需要的欄位 */
    record Suggested(int lineNo, Long ingredientId, BigDecimal qty, BigDecimal price) {
    }

    private QuoteMetrics() {
    }

    static void recordSuggestions(Quote quote, List<SuggestedLine> lines) {
        quote.setParsedCount(lines.size());
        List<Suggested> compact = lines.stream()
            .map(l -> new Suggested(l.lineNo(), l.ingredientId(), l.newQty(), l.newPrice()))
            .toList();
        try {
            String json = JSON.writeValueAsString(compact);
            quote.setSuggestedLines(json.length() <= MAX_JSON_LENGTH ? json : null);
        } catch (JsonProcessingException e) {
            quote.setSuggestedLines(null);
        }
    }

    static void recordApplied(Quote quote, List<ConfirmedLine> confirmed) {
        quote.setAppliedCount(confirmed.size());
        if (quote.getSuggestedLines() == null) return;
        try {
            Map<Integer, Suggested> byLine = JSON.readValue(quote.getSuggestedLines(), new TypeReference<List<Suggested>>() { })
                .stream().collect(Collectors.toMap(Suggested::lineNo, Function.identity(), (a, b) -> a));
            int corrected = 0;
            for (ConfirmedLine line : confirmed) {
                Suggested s = line.lineNo() == null ? null : byLine.get(line.lineNo());
                if (s == null || !Objects.equals(s.ingredientId(), line.ingredientId())
                        || !sameNumber(s.qty(), line.purchaseQty()) || !sameNumber(s.price(), line.purchasePrice())) {
                    corrected++;
                }
            }
            quote.setCorrectedCount(corrected);
        } catch (JsonProcessingException e) {
            quote.setCorrectedCount(null);
        }
    }

    /** 1000 與 1000.000 視為相同；建議值是空的（解析不出來）而使用者補上了，算修正 */
    private static boolean sameNumber(BigDecimal suggested, BigDecimal confirmed) {
        return suggested != null && confirmed != null && suggested.compareTo(confirmed) == 0;
    }
}
