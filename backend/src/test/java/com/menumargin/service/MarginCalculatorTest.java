package com.menumargin.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MarginCalculatorTest {

    static final BigDecimal TARGET = new BigDecimal("65");

    @Test
    void costRatioIsRoundedForDisplayButComparisonUsesExactValue() {
        // 培根蛋吐司：成本 36.70／售價 105 = 34.95%，顯示 35.0%，但沒有超過 35% 上限
        BigDecimal cost = new BigDecimal("36.70"), price = new BigDecimal("105");

        assertThat(MarginCalculator.costRatioPct(cost, price)).isEqualByComparingTo("35.0");
        assertThat(MarginCalculator.belowTarget(cost, price, TARGET)).isFalse();
        assertThat(MarginCalculator.belowTarget(new BigDecimal("37.70"), price, TARGET)).isTrue();
    }

    @Test
    void suggestedPriceRoundsUpToNextFiveDollars() {
        // 45.70 / 0.35 = 130.57 → 135；68.60 / 0.35 = 196.0 → 200；35.00 / 0.35 = 100 → 剛好 100
        assertThat(MarginCalculator.suggestedPrice(new BigDecimal("45.70"), TARGET)).isEqualByComparingTo("135");
        assertThat(MarginCalculator.suggestedPrice(new BigDecimal("68.60"), TARGET)).isEqualByComparingTo("200");
        assertThat(MarginCalculator.suggestedPrice(new BigDecimal("35.00"), TARGET)).isEqualByComparingTo("100");
    }
}
