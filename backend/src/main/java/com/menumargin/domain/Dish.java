package com.menumargin.domain;

import com.menumargin.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** 菜色與它的配方 */
@Getter @Setter @Entity
public class Dish extends BaseEntity {
    private Long storeId;
    private String name;
    private BigDecimal price;
    private Instant createdAt;

    @OneToMany(mappedBy = "dish", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RecipeItem> recipe = new ArrayList<>();

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
