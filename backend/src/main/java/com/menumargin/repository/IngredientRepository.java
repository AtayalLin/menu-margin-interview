package com.menumargin.repository;

import com.menumargin.domain.Ingredient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** 所有查詢都帶 storeId：店家只能看到自己的食材（越權防護在資料存取層就收斂） */
public interface IngredientRepository extends JpaRepository<Ingredient, Long> {
    List<Ingredient> findByStoreIdOrderByName(Long storeId);
    Optional<Ingredient> findByIdAndStoreId(Long id, Long storeId);
}
