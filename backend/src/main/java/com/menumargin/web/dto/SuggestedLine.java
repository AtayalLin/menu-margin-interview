package com.menumargin.web.dto;

import com.menumargin.domain.BaseUnit;

import java.math.BigDecimal;
import java.util.List;

/**
 * 解析後給使用者確認的一筆建議。
 * ingredientId 為 null 代表找不到對應的食材；newQty／newPrice 為 null 代表原文沒寫或解析不出來。
 * unitCostChangePct：單位成本變動百分比；warnings：需要使用者特別確認的地方。
 */
public record SuggestedLine(
    int lineNo,
    String sourceText,
    String mentionedName,
    Long ingredientId,
    String ingredientName,
    BaseUnit baseUnit,
    BigDecimal currentQty,
    BigDecimal currentPrice,
    BigDecimal newQty,
    BigDecimal newPrice,
    BigDecimal unitCostChangePct,
    List<String> warnings) {
}
