package com.menumargin.web.dto;

import java.math.BigDecimal;

/**
 * 一道菜的毛利結果。
 * previousCostRatioPct 只在套用報價後的回應中有值，讓前端標示「因這次調價才虧錢」的菜。
 * suggestedPrice 只在低於目標時有值。
 */
public record DishMarginView(
    Long id,
    String name,
    BigDecimal price,
    BigDecimal cost,
    BigDecimal costRatioPct,
    BigDecimal previousCostRatioPct,
    boolean belowTarget,
    BigDecimal suggestedPrice) {
}
