-- MenuMargin 資料表結構。同一份 SQL 同時在 H2（MySQL 相容模式）與 MySQL 8.4 執行。
-- 時間欄位一律存 UTC（application.yml 設定 hibernate.jdbc.time_zone=UTC）。
-- CHECK 約束是資料正確性的最後一道防線：即使程式驗證漏掉，資料庫也拒絕負數價格等錯誤資料。

-- 店家：資料隔離的單位。每個帳號只屬於一家店，只能存取自己店的資料。
CREATE TABLE store (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    code              VARCHAR(40)   NOT NULL,
    name              VARCHAR(100)  NOT NULL,
    -- 目標毛利率（%），例如 65.00 代表食材成本不超過售價的 35%
    target_margin_pct DECIMAL(5, 2) NOT NULL,
    created_at        DATETIME(6)   NOT NULL,
    CONSTRAINT uk_store_code UNIQUE (code),
    CONSTRAINT ck_store_target CHECK (target_margin_pct > 0 AND target_margin_pct < 100)
);

CREATE TABLE app_user (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    store_id      BIGINT       NOT NULL,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,   -- 只存 BCrypt 雜湊
    display_name  VARCHAR(50)  NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uk_app_user_username UNIQUE (username),
    CONSTRAINT fk_app_user_store FOREIGN KEY (store_id) REFERENCES store (id)
);

-- 食材：記錄「進貨規格」，單位成本由程式計算 = purchase_price / purchase_qty
-- 例：雞胸肉一包 1000 g 賣 185 元 → base_unit=G, purchase_qty=1000, purchase_price=185 → 0.185 元/g
CREATE TABLE ingredient (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    store_id       BIGINT         NOT NULL,
    name           VARCHAR(50)    NOT NULL,
    base_unit      VARCHAR(10)    NOT NULL,   -- G 公克／ML 毫升／PCS 個
    purchase_qty   DECIMAL(12, 3) NOT NULL,   -- 一個進貨單位含多少 base_unit
    purchase_price DECIMAL(12, 2) NOT NULL,   -- 一個進貨單位的價格（新台幣）
    updated_at     DATETIME(6)    NOT NULL,
    CONSTRAINT uk_ingredient_store_name UNIQUE (store_id, name),
    CONSTRAINT fk_ingredient_store FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT ck_ingredient_unit CHECK (base_unit IN ('G', 'ML', 'PCS')),
    CONSTRAINT ck_ingredient_qty CHECK (purchase_qty > 0),
    CONSTRAINT ck_ingredient_price CHECK (purchase_price > 0)
);

-- 菜色
CREATE TABLE dish (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    store_id          BIGINT         NOT NULL,
    name              VARCHAR(50)    NOT NULL,
    price             DECIMAL(10, 2) NOT NULL,
    created_at        DATETIME(6)    NOT NULL,
    CONSTRAINT uk_dish_store_name UNIQUE (store_id, name),
    CONSTRAINT fk_dish_store FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT ck_dish_price CHECK (price > 0)
);

-- 配方：一份菜用多少食材（單位同食材的 base_unit）
-- 菜色與食材必須屬於同一家店，由 service 層檢查（跨表條件無法用 CHECK 表達）
CREATE TABLE recipe_item (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    dish_id       BIGINT         NOT NULL,
    ingredient_id BIGINT         NOT NULL,
    quantity      DECIMAL(12, 3) NOT NULL,
    CONSTRAINT uk_recipe_dish_ingredient UNIQUE (dish_id, ingredient_id),
    CONSTRAINT fk_recipe_dish FOREIGN KEY (dish_id) REFERENCES dish (id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id),
    CONSTRAINT ck_recipe_qty CHECK (quantity > 0)
);

-- 報價單：使用者貼上的供應商訊息。解析結果回給前端讓使用者逐筆確認，確認後才 APPLIED 並更新食材價格。
-- 已套用的報價不能再套用一次（重複操作 → 409）。
CREATE TABLE quote (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    store_id   BIGINT        NOT NULL,
    raw_text   VARCHAR(2000) NOT NULL,   -- 長度上限同時限制送給 AI 的輸入量
    status     VARCHAR(20)   NOT NULL,
    version    BIGINT        NOT NULL,   -- 樂觀鎖：同一張報價同時送出兩次，只有一次會成功
    created_at DATETIME(6)   NOT NULL,
    applied_at DATETIME(6),
    CONSTRAINT fk_quote_store FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT ck_quote_status CHECK (status IN ('PENDING', 'APPLIED', 'DISCARDED'))
);
