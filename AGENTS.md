# AGENTS.md

給 AI 開發工具（Claude Code、Codex、Cursor 等）的專案說明。開始任何修改前先讀完本文件。回覆使用繁體中文。

## 專案

MenuMargin 菜單毛利守門員：小餐飲店貼上供應商的調價訊息，AI 解析成「食材／新單價」並由使用者逐筆確認，系統重算每道菜的成本與毛利，標出低於目標毛利的菜並給出建議售價。

本專案是彩虹小馬工作室工程師初試（**前端職缺**）的作品，截止 2026-12-23。評分重點見初試簡報第 10 頁：創意與問題理解 25、市場與產品思維 25、MVP 與工程品質 25、AI 協作 15、資安 10。

| 位置 | 技術 |
|---|---|
| `frontend/` | Nuxt 4 + Vue 3 + Pinia + Vuetify + Zod，Vitest |
| `frontend/server/api/[...path].ts` | BFF 代理：瀏覽器只呼叫同源 `/api/**`，轉發到 Spring Boot |
| `backend/` | Spring Boot 3.5（Java 17）+ JPA + Flyway + Spring Security JWT，springdoc Swagger |
| 資料庫 | 本機開發／測試：H2 記憶體（MySQL 相容模式）；Docker：MySQL 8.4 |

沿用的既有作品：`restaurant-inventory-system-api`（JWT、ProblemDetail、Docker 寫法）、`foodhub-Interview`（Nuxt 結構、交付文件格式）、`restaurant-inventory-system-React`（金鑰只在伺服器端、AI 不算數字）。

## 指令

```bash
# 後端（不需要 .env，不需要 MySQL）
cd backend && ./mvnw spring-boot:run      # http://localhost:8080/swagger-ui.html
cd backend && ./mvnw test

# 前端（後端需先啟動）
cd frontend && npm install && npm run dev # http://localhost:3000
cd frontend && npm test

# 全部一起（需先 cp .env.example .env 並填入資料庫密碼）
docker compose up --build
docker compose down -v && docker compose up -d   # 重置成示範資料
node scripts/security-check.mjs                  # 經過 BFF 的資安與流程檢查
node scripts/secret-scan.mjs                     # 確認 .env 的秘密沒有進入 git

# 代客建檔（真實店家資料放 onboarding/，已被 git 忽略；範本在 docs/onboarding-template）
docker compose run --rm -v "$PWD/onboarding/<店家>:/onboarding:ro" -e APP_ONBOARD_DIR=/onboarding -e ONBOARD_PASSWORD=<初始密碼> backend
# 試用指標（Q5）：見 scripts/trial-metrics.sql 開頭的用法
```

交付文件：`PROPOSAL.md`（Q1–Q5）、`AI_USAGE.md`、`SECURITY.md`、`README.md`（驗收步驟、成果展示截圖在 `docs/screenshots/`）、`DEMO_GUIDE.md`（操作與演示手冊）。程式或行為有變動時，同步更新對應的文件與截圖。

## 不能破壞的規則

| 規則 | 原因 |
|---|---|
| **AI 只負責把文字整理成結構化資料，所有金額、成本、毛利一律由程式計算** | 避免 AI 算錯數字；簡報第 8 頁 |
| AI 解析結果必須通過 schema 驗證，並經使用者逐筆確認後才寫入資料庫 | 防 prompt injection 與錯誤解析 |
| AI 金鑰只在 Spring Boot 讀取（`AI_API_KEY`），不得出現在前端、`runtimeConfig.public`、程式碼或提示詞 | 簡報第 7 頁共同底線 |
| 店家身分只取自 JWT，不採用 body／query 帶來的 storeId；越權存取在後端擋下 | 前端隱藏按鈕不等於授權 |
| 使用者輸入與 AI 輸出一律以純文字渲染，禁止 `v-html` | XSS |
| 真實店家資料不進 git：新店家用代客建檔工具匯入，不寫進 migration | 簡報第 7 頁：不得提交未授權的資料 |
| 資料表只由 Flyway migration（`backend/src/main/resources/db/migration`）建立，`ddl-auto=validate` | 可重現的測試資料 |
| 錯誤回應使用 ProblemDetail，不回傳堆疊或內部訊息 | 錯誤回應與日誌 |
| 預設 `AI_MODE=mock`，沒有金鑰也能完整操作 | 審閱者可重現 |

## 工作方式

1. 先寫會失敗的測試描述新行為，再實作。
2. 範圍控制：每個改動都要對應到核心流程或簡報要求，刻意不做 POS 串接、照片 OCR、多門市。
3. commit 小而獨立，訊息採 Conventional Commits。
4. 重要的 AI 協作決策（採納、修正、拒絕）記錄到 `AI_USAGE.md`；資安測試結果記錄到 `SECURITY.md`。
5. 未驗證的市場數字在 `PROPOSAL.md` 一律標示為「假設」。
