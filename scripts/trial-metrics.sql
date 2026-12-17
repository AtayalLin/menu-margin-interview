-- Q5 試用期指標：每家店一列（MySQL）。
-- 用法（Docker，PowerShell 與 bash 都適用）：
--   docker compose cp scripts/trial-metrics.sql db:/tmp/trial-metrics.sql
--   docker compose exec db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set=utf8mb4 -t menumargin < /tmp/trial-metrics.sql'
--
-- 對照 PROPOSAL Q5 的成功門檻：
--   貼上次數        → 每家至少 2 次
--   不需修正比例    → 80% 以上（=（套用 − 修正）÷ 解析；刪除的筆數也算修正）
--   沒有套用的報價  → 貼上後放棄，可能是解析太差或只是看看
SELECT
    s.name                                                        AS 店家,
    COUNT(q.id)                                                   AS 貼上次數,
    COALESCE(SUM(q.status = 'APPLIED'), 0)                        AS 已套用,
    COALESCE(SUM(q.status = 'PENDING'), 0)                        AS 未套用,
    ROUND(AVG(CASE WHEN q.status = 'APPLIED'
              THEN TIMESTAMPDIFF(SECOND, q.created_at, q.applied_at) END)) AS 平均確認秒數,
    SUM(q.parsed_count)                                           AS 解析筆數,
    SUM(q.applied_count)                                          AS 套用筆數,
    SUM(q.corrected_count)                                        AS 修正筆數,
    ROUND(100 * SUM(CASE WHEN q.status = 'APPLIED' THEN q.applied_count - q.corrected_count END)
              / NULLIF(SUM(CASE WHEN q.status = 'APPLIED' THEN q.parsed_count END), 0), 1) AS 不需修正比例,
    MIN(q.created_at)                                             AS 第一次使用,
    MAX(q.created_at)                                             AS 最近一次使用
FROM store s
LEFT JOIN quote q ON q.store_id = s.id
GROUP BY s.id, s.name
ORDER BY s.id;
