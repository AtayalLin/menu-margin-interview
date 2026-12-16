package com.menumargin.repository;

import com.menumargin.domain.Dish;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DishRepository extends JpaRepository<Dish, Long> {

    /** 一次載入配方與食材，計算毛利時不會每道菜各查一次（避免 N+1 查詢） */
    @EntityGraph(attributePaths = {"recipe", "recipe.ingredient"})
    List<Dish> findByStoreIdOrderById(Long storeId);

    @EntityGraph(attributePaths = {"recipe", "recipe.ingredient"})
    Optional<Dish> findByIdAndStoreId(Long id, Long storeId);
}
