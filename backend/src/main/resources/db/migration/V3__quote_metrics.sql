-- Q5 驗證計畫要量的指標：解析出幾筆、最後套用幾筆、其中幾筆被使用者改過。
-- 「不需修正的解析筆數比例」=（套用 − 修正）÷ 解析；刪除的筆數 = 解析 − 套用。
-- suggested_lines 存解析當下的建議（JSON，只有食材 ID、數量、價格），套用時拿來比對使用者送出的值。
ALTER TABLE quote ADD COLUMN suggested_lines VARCHAR(8000);
ALTER TABLE quote ADD COLUMN parsed_count INT;
ALTER TABLE quote ADD COLUMN applied_count INT;
ALTER TABLE quote ADD COLUMN corrected_count INT;
