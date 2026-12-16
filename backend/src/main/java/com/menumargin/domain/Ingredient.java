package com.menumargin.domain;

import com.menumargin.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 食材：記錄「進貨規格」（一包多少、多少錢），單位成本由程式計算。
 * 例：雞胸肉 1000 g 185 元 → 0.185 元/g。供應商報價通常就是這種格式，使用者照著輸入即可。
 */
@Getter @Setter @Entity
public class Ingredient extends BaseEntity {
    private Long storeId;
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR) // 存成一般字串欄位，不用 MySQL 的 ENUM 型別
    private BaseUnit baseUnit;

    private BigDecimal purchaseQty;
    private BigDecimal purchasePrice;

    private Instant updatedAt;

    @PrePersist @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }
}
