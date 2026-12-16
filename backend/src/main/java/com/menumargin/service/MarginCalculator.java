package com.menumargin.service;

import com.menumargin.domain.Dish;
import com.menumargin.domain.Ingredient;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 成本與毛利計算。所有數字都由這裡用 BigDecimal 計算，不交給 AI。
 *
 * 食材單位成本 = 進貨價格 / 進貨數量
 * 菜色成本     = Σ 配方用量 × 食材單位成本（四捨五入到小數 2 位）
 * 食材成本率   = 成本 / 售價
 * 低於目標     = 成本率 > (100% − 目標毛利率)
 * 建議售價     = 成本 / (1 − 目標毛利率)，無條件進位到 5 元（店家定價的習慣單位）
 */
public final class MarginCalculator {

    static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    static final BigDecimal PRICE_STEP = BigDecimal.valueOf(5);

    private MarginCalculator() {
    }

    public static BigDecimal unitCost(Ingredient ingredient) {
        return ingredient.getPurchasePrice().divide(ingredient.getPurchaseQty(), 6, RoundingMode.HALF_UP);
    }

    public static BigDecimal dishCost(Dish dish) {
        return dish.getRecipe().stream()
            .map(r -> r.getQuantity().multiply(unitCost(r.getIngredient())))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);
    }

    /** 食材成本率（%），小數 1 位 */
    public static BigDecimal costRatioPct(BigDecimal cost, BigDecimal price) {
        return cost.multiply(HUNDRED).divide(price, 1, RoundingMode.HALF_UP);
    }

    /** 用未四捨五入的乘法比較，避免 34.95% 被顯示成 35.0% 後誤判 */
    public static boolean belowTarget(BigDecimal cost, BigDecimal price, BigDecimal targetMarginPct) {
        return cost.multiply(HUNDRED).compareTo(price.multiply(HUNDRED.subtract(targetMarginPct))) > 0;
    }

    public static BigDecimal suggestedPrice(BigDecimal cost, BigDecimal targetMarginPct) {
        BigDecimal exact = cost.multiply(HUNDRED).divide(HUNDRED.subtract(targetMarginPct), 6, RoundingMode.HALF_UP);
        return exact.divide(PRICE_STEP, 0, RoundingMode.CEILING).multiply(PRICE_STEP);
    }
}
