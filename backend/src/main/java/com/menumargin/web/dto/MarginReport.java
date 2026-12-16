package com.menumargin.web.dto;

import java.math.BigDecimal;
import java.util.List;

/** maxCostRatioPct = 100 − 目標毛利率，方便前端直接顯示「成本率上限 35%」 */
public record MarginReport(
    String storeName,
    BigDecimal targetMarginPct,
    BigDecimal maxCostRatioPct,
    List<DishMarginView> dishes) {
}
