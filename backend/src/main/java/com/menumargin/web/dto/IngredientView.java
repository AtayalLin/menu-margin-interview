package com.menumargin.web.dto;

import com.menumargin.domain.BaseUnit;

import java.math.BigDecimal;
import java.time.Instant;

/** updatedAt：價格最後一次更新的時間（建檔或套用報價），讓店家看得出哪些是剛更新的 */
public record IngredientView(Long id, String name, BaseUnit baseUnit, BigDecimal purchaseQty, BigDecimal purchasePrice,
                             Instant updatedAt) {
}
