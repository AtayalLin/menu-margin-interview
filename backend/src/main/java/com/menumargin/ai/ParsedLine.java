package com.menumargin.ai;

import java.math.BigDecimal;

/**
 * 解析器的原始輸出（尚未驗證、尚未對應到資料庫的食材）。
 * unit 只允許 g、kg、ml、l、pcs 或 null；其他值在 QuoteService 會被視為未提供規格。
 */
public record ParsedLine(String sourceText, String ingredientName, BigDecimal quantity, String unit, BigDecimal price) {
}
