package com.menumargin.web.dto;

import com.menumargin.domain.BaseUnit;

import java.math.BigDecimal;

public record IngredientView(Long id, String name, BaseUnit baseUnit, BigDecimal purchaseQty, BigDecimal purchasePrice) {
}
