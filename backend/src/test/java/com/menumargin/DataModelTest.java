package com.menumargin;

import com.menumargin.auth.AppUserRepository;
import com.menumargin.domain.BaseUnit;
import com.menumargin.domain.Ingredient;
import com.menumargin.repository.DishRepository;
import com.menumargin.repository.IngredientRepository;
import com.menumargin.repository.StoreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 資料模型與示範資料：Flyway 建表＋種子、店家隔離、資料庫層的錯誤資料防護 */
@SpringBootTest
@Transactional
class DataModelTest {

    @Autowired StoreRepository stores;
    @Autowired IngredientRepository ingredients;
    @Autowired DishRepository dishes;
    @Autowired AppUserRepository users;

    @Test
    void seedDataIsLoaded() {
        Long brunch = stores.findByCode("brunch").orElseThrow().getId();

        assertThat(ingredients.findByStoreIdOrderByName(brunch)).hasSize(8);
        assertThat(dishes.findByStoreIdOrderById(brunch))
            .hasSize(5)
            .allSatisfy(d -> assertThat(d.getRecipe()).isNotEmpty());
    }

    @Test
    void demoUsersStoreOnlyPasswordHash() {
        var demo = users.findByUsername("demo").orElseThrow();

        assertThat(demo.getStoreId()).isEqualTo(stores.findByCode("brunch").orElseThrow().getId());
        assertThat(demo.getPasswordHash()).startsWith("$2").isNotEqualTo("demo1234");
    }

    @Test
    void storeCannotReadAnotherStoresData() {
        Long brunch = stores.findByCode("brunch").orElseThrow().getId();
        Long bento = stores.findByCode("bento").orElseThrow().getId();
        Long brunchIngredientId = ingredients.findByStoreIdOrderByName(brunch).get(0).getId();
        Long brunchDishId = dishes.findByStoreIdOrderById(brunch).get(0).getId();

        assertThat(ingredients.findByIdAndStoreId(brunchIngredientId, bento)).isEmpty();
        assertThat(dishes.findByIdAndStoreId(brunchDishId, bento)).isEmpty();
    }

    @Test
    void databaseRejectsNonPositivePrice() {
        Ingredient bad = new Ingredient();
        bad.setStoreId(stores.findByCode("brunch").orElseThrow().getId());
        bad.setName("測試食材");
        bad.setBaseUnit(BaseUnit.G);
        bad.setPurchaseQty(new BigDecimal("1000"));
        bad.setPurchasePrice(new BigDecimal("-1"));

        // 即使程式驗證漏掉，資料庫的 CHECK 約束也會拒絕
        assertThatThrownBy(() -> ingredients.saveAndFlush(bad))
            .isInstanceOf(DataIntegrityViolationException.class);
    }
}
