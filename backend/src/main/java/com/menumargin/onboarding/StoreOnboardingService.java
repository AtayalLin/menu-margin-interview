package com.menumargin.onboarding;

import com.menumargin.auth.AppUser;
import com.menumargin.auth.AppUserRepository;
import com.menumargin.domain.BaseUnit;
import com.menumargin.domain.Dish;
import com.menumargin.domain.Ingredient;
import com.menumargin.domain.RecipeItem;
import com.menumargin.domain.Store;
import com.menumargin.repository.DishRepository;
import com.menumargin.repository.IngredientRepository;
import com.menumargin.repository.StoreRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

/**
 * 代客建檔：試用期間由開發者把店家的菜單整理成 4 個 CSV，一次匯入（PROPOSAL Q3、Q5）。
 * 店家本身不能編輯食材與配方（Q3 刻意不做），價格之後一律透過「貼上報價 → 確認」更新。
 *
 * <ul>
 *   <li>store.csv：code,name,target_margin_pct,username,display_name（一列）</li>
 *   <li>ingredients.csv：name,unit,purchase_qty,purchase_price（unit 為 G／ML／PCS）</li>
 *   <li>dishes.csv：name,price</li>
 *   <li>recipes.csv：dish,ingredient,quantity（用量的單位同食材的 unit）</li>
 * </ul>
 *
 * 先驗證全部內容，有任何錯誤就整批不寫入，錯誤訊息會指出「哪個檔案、第幾行」。
 * 真實店家的 CSV 放在 repo 之外（或 gitignore 的 onboarding/ 資料夾），不會被提交。
 */
@Service
public class StoreOnboardingService {

    static final int MIN_PASSWORD_LENGTH = 8;

    private final StoreRepository stores;
    private final AppUserRepository users;
    private final IngredientRepository ingredients;
    private final DishRepository dishes;
    private final PasswordEncoder passwordEncoder;

    StoreOnboardingService(StoreRepository stores, AppUserRepository users, IngredientRepository ingredients,
                           DishRepository dishes, PasswordEncoder passwordEncoder) {
        this.stores = stores;
        this.users = users;
        this.ingredients = ingredients;
        this.dishes = dishes;
        this.passwordEncoder = passwordEncoder;
    }

    public record Result(String storeName, String username, int ingredientCount, int dishCount, int recipeCount) {
    }

    @Transactional
    public Result importFrom(Path dir, String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new OnboardingException("密碼至少要 " + MIN_PASSWORD_LENGTH + " 個字元（用環境變數 ONBOARD_PASSWORD 設定）");
        }

        // ── 1. 讀取並驗證全部內容（還沒寫入任何資料）──
        List<Row> storeRows = read(dir, "store.csv", "code", "name", "target_margin_pct", "username", "display_name");
        if (storeRows.size() != 1) throw new OnboardingException("store.csv 只能有一列店家資料");
        Row s = storeRows.get(0);
        String code = s.text(0, 40);
        if (!code.matches("[a-z0-9-]+")) throw s.error("code 只能用小寫英文、數字與 -");
        if (stores.findByCode(code).isPresent()) throw s.error("店家代碼 " + code + " 已經存在");
        BigDecimal target = s.number(2);
        if (target.compareTo(BigDecimal.ZERO) <= 0 || target.compareTo(BigDecimal.valueOf(100)) >= 0) {
            throw s.error("target_margin_pct 要介於 0 到 100 之間");
        }
        String username = s.text(3, 50);
        if (!username.matches("[A-Za-z0-9._-]+")) throw s.error("username 只能用英文、數字與 . _ -");
        if (users.findByUsername(username).isPresent()) throw s.error("帳號 " + username + " 已經存在");

        Map<String, Row> ingredientRows = new LinkedHashMap<>();
        for (Row r : read(dir, "ingredients.csv", "name", "unit", "purchase_qty", "purchase_price")) {
            String name = r.text(0, 50);
            if (ingredientRows.putIfAbsent(name, r) != null) throw r.error("食材「" + name + "」重複");
            r.unit(1);
            r.positive(2);
            r.positive(3);
        }
        Map<String, Row> dishRows = new LinkedHashMap<>();
        for (Row r : read(dir, "dishes.csv", "name", "price")) {
            String name = r.text(0, 50);
            if (dishRows.putIfAbsent(name, r) != null) throw r.error("菜色「" + name + "」重複");
            r.positive(1);
        }
        List<Row> recipeRows = read(dir, "recipes.csv", "dish", "ingredient", "quantity");
        Set<String> seenPairs = new HashSet<>();
        Set<String> dishesWithRecipe = new HashSet<>();
        for (Row r : recipeRows) {
            String dish = r.text(0, 50);
            String ingredient = r.text(1, 50);
            if (!dishRows.containsKey(dish)) throw r.error("dishes.csv 沒有菜色「" + dish + "」");
            if (!ingredientRows.containsKey(ingredient)) throw r.error("ingredients.csv 沒有食材「" + ingredient + "」");
            if (!seenPairs.add(dish + "\u0000" + ingredient)) throw r.error("「" + dish + "」的「" + ingredient + "」重複");
            r.positive(2);
            dishesWithRecipe.add(dish);
        }
        for (var e : dishRows.entrySet()) {
            if (!dishesWithRecipe.contains(e.getKey())) throw e.getValue().error("菜色「" + e.getKey() + "」在 recipes.csv 沒有任何食材");
        }

        // ── 2. 全部通過才寫入（同一個交易，失敗會整批復原）──
        Store store = new Store();
        store.setCode(code);
        store.setName(s.text(1, 100));
        store.setTargetMarginPct(target);
        store.setCreatedAt(Instant.now());
        stores.save(store);

        AppUser user = new AppUser();
        user.setStoreId(store.getId());
        user.setUsername(username);
        user.setDisplayName(s.text(4, 50));
        user.setPasswordHash(passwordEncoder.encode(password));
        users.save(user);

        Map<String, Ingredient> savedIngredients = new HashMap<>();
        for (var e : ingredientRows.entrySet()) {
            Row r = e.getValue();
            Ingredient i = new Ingredient();
            i.setStoreId(store.getId());
            i.setName(e.getKey());
            i.setBaseUnit(r.unit(1));
            i.setPurchaseQty(r.positive(2));
            i.setPurchasePrice(r.positive(3));
            savedIngredients.put(e.getKey(), ingredients.save(i));
        }
        Map<String, Dish> savedDishes = new LinkedHashMap<>();
        for (var e : dishRows.entrySet()) {
            Dish d = new Dish();
            d.setStoreId(store.getId());
            d.setName(e.getKey());
            d.setPrice(e.getValue().positive(1));
            savedDishes.put(e.getKey(), d);
        }
        for (Row r : recipeRows) {
            Dish d = savedDishes.get(r.text(0, 50));
            RecipeItem item = new RecipeItem();
            item.setDish(d);
            item.setIngredient(savedIngredients.get(r.text(1, 50)));
            item.setQuantity(r.positive(2));
            d.getRecipe().add(item);
        }
        dishes.saveAll(savedDishes.values());

        return new Result(store.getName(), username, savedIngredients.size(), savedDishes.size(), recipeRows.size());
    }

    // ── CSV 讀取：簡單格式，欄位內不能有逗號；第一列是標題 ──

    private static List<Row> read(Path dir, String file, String... header) {
        Path path = dir.resolve(file);
        if (!Files.isRegularFile(path)) throw new OnboardingException("找不到 " + file);
        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new OnboardingException("無法讀取 " + file + "（請存成 UTF-8）");
        }
        if (lines.isEmpty() || !stripBom(lines.get(0)).trim().equals(String.join(",", header))) {
            throw new OnboardingException(file + " 第 1 行的標題必須是：" + String.join(",", header));
        }
        List<Row> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] cells = line.split(",", -1);
            Row row = new Row(file, i + 1, Arrays.stream(cells).map(String::trim).toArray(String[]::new));
            if (cells.length != header.length) throw row.error("應該有 " + header.length + " 個欄位，實際是 " + cells.length + " 個（欄位內不能有逗號）");
            rows.add(row);
        }
        return rows;
    }

    private static String stripBom(String s) {
        return s.startsWith("﻿") ? s.substring(1) : s;
    }

    private record Row(String file, int lineNo, String[] cells) {
        OnboardingException error(String message) {
            return new OnboardingException(file + " 第 " + lineNo + " 行：" + message);
        }

        String text(int i, int maxLength) {
            String v = cells[i];
            if (v.isEmpty()) throw error("第 " + (i + 1) + " 欄不能空白");
            if (v.length() > maxLength) throw error("第 " + (i + 1) + " 欄最多 " + maxLength + " 個字");
            return v;
        }

        BigDecimal number(int i) {
            try {
                return new BigDecimal(text(i, 20));
            } catch (NumberFormatException e) {
                throw error("第 " + (i + 1) + " 欄必須是數字：" + cells[i]);
            }
        }

        BigDecimal positive(int i) {
            BigDecimal n = number(i);
            if (n.signum() <= 0) throw error("第 " + (i + 1) + " 欄必須大於 0");
            return n;
        }

        BaseUnit unit(int i) {
            try {
                return BaseUnit.valueOf(text(i, 10).toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw error("unit 只能是 G、ML 或 PCS：" + cells[i]);
            }
        }
    }

    public static class OnboardingException extends RuntimeException {
        OnboardingException(String message) {
            super(message);
        }
    }
}
