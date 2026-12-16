-- 示範資料（虛構店家與價格，不含真實個資）。帳號由 DemoUserSeeder 在啟動時建立，密碼才能由 DEMO_PASSWORD 設定。
-- 用 code／name 子查詢取得 id，不寫死自動編號，H2 與 MySQL 結果一致。
--
-- 設計目的：套用 README 的示範報價（雞胸肉 185→210、雞蛋 165→195、鮮奶油 260→300）後，
--   雞胸凱薩沙拉 33.4%→36.6%、奶油雞肉義大利麵 34.7%→38.1%、培根蛋吐司 35.0%→35.9% 食材成本率超過 35%（低於目標毛利 65%），
--   香煎雞胸早午餐盤與起司歐姆蛋維持在目標內。

INSERT INTO store (code, name, target_margin_pct, created_at) VALUES ('brunch', '晨光早午餐（示範）', 65.00, '2026-12-01 00:00:00');
INSERT INTO store (code, name, target_margin_pct, created_at) VALUES ('bento', '巷口便當（越權測試用）', 60.00, '2026-12-01 00:00:00');

-- ── 晨光早午餐：食材（進貨規格與價格）──
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '雞胸肉', 'G', 1000, 185, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '雞蛋', 'PCS', 30, 165, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '厚片吐司', 'PCS', 8, 60, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '培根', 'G', 1000, 280, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '起司片', 'PCS', 84, 420, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '生菜', 'G', 1000, 90, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '鮮奶油', 'ML', 1000, 260, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '義大利麵', 'G', 500, 60, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';

-- ── 晨光早午餐：菜色 ──
INSERT INTO dish (store_id, name, price, created_at) SELECT id, '香煎雞胸早午餐盤', 220, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO dish (store_id, name, price, created_at) SELECT id, '雞胸凱薩沙拉', 125, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO dish (store_id, name, price, created_at) SELECT id, '奶油雞肉義大利麵', 180, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO dish (store_id, name, price, created_at) SELECT id, '培根蛋吐司', 105, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';
INSERT INTO dish (store_id, name, price, created_at) SELECT id, '起司歐姆蛋', 120, '2026-12-01 00:00:00' FROM store WHERE code = 'brunch';

-- ── 晨光早午餐：配方（數量單位同食材的 base_unit）──
INSERT INTO recipe_item (dish_id, ingredient_id, quantity)
SELECT d.id, i.id, r.qty FROM dish d
JOIN ingredient i ON i.store_id = d.store_id
JOIN (
              SELECT '香煎雞胸早午餐盤' AS dish_name, '雞胸肉'   AS ing_name, 150 AS qty
    UNION ALL SELECT '香煎雞胸早午餐盤', '雞蛋',     2
    UNION ALL SELECT '香煎雞胸早午餐盤', '厚片吐司', 1
    UNION ALL SELECT '香煎雞胸早午餐盤', '生菜',     50
    UNION ALL SELECT '雞胸凱薩沙拉',     '雞胸肉',   120
    UNION ALL SELECT '雞胸凱薩沙拉',     '生菜',     100
    UNION ALL SELECT '雞胸凱薩沙拉',     '起司片',   1
    UNION ALL SELECT '雞胸凱薩沙拉',     '雞蛋',     1
    UNION ALL SELECT '奶油雞肉義大利麵', '義大利麵', 120
    UNION ALL SELECT '奶油雞肉義大利麵', '雞胸肉',   120
    UNION ALL SELECT '奶油雞肉義大利麵', '鮮奶油',   80
    UNION ALL SELECT '奶油雞肉義大利麵', '起司片',   1
    UNION ALL SELECT '培根蛋吐司',       '厚片吐司', 2
    UNION ALL SELECT '培根蛋吐司',       '培根',     40
    UNION ALL SELECT '培根蛋吐司',       '雞蛋',     1
    UNION ALL SELECT '培根蛋吐司',       '起司片',   1
    UNION ALL SELECT '起司歐姆蛋',       '雞蛋',     3
    UNION ALL SELECT '起司歐姆蛋',       '起司片',   2
    UNION ALL SELECT '起司歐姆蛋',       '鮮奶油',   30
    UNION ALL SELECT '起司歐姆蛋',       '生菜',     30
) r ON r.dish_name = d.name AND r.ing_name = i.name
WHERE d.store_id = (SELECT id FROM store WHERE code = 'brunch');

-- ── 巷口便當：只放一筆，用來驗證 A 店讀不到 B 店的資料 ──
INSERT INTO ingredient (store_id, name, base_unit, purchase_qty, purchase_price, updated_at)
SELECT id, '去骨雞腿', 'PCS', 10, 450, '2026-12-01 00:00:00' FROM store WHERE code = 'bento';
INSERT INTO dish (store_id, name, price, created_at) SELECT id, '雞腿便當', 110, '2026-12-01 00:00:00' FROM store WHERE code = 'bento';
INSERT INTO recipe_item (dish_id, ingredient_id, quantity)
SELECT d.id, i.id, 1 FROM dish d JOIN ingredient i ON i.store_id = d.store_id
WHERE d.name = '雞腿便當' AND i.name = '去骨雞腿';
