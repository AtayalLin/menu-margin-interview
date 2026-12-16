package com.menumargin.domain;

import com.menumargin.common.BaseEntity;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** 店家：資料隔離的單位，每個帳號只屬於一家店 */
@Getter @Setter @Entity
public class Store extends BaseEntity {
    private String code;
    private String name;
    /** 目標毛利率（%），例如 65.00 代表食材成本不超過售價的 35% */
    private BigDecimal targetMarginPct;
    private Instant createdAt;
}
