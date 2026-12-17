# 操作與演示手冊

這份手冊帶你從零開始把 MenuMargin 跑起來，並一步一步演示每個功能。

- **剛入門的工程師**：照「一、啟動」做一次，再照「二、演示劇本」點一遍，大約 15 分鐘。每一步都寫了「你會看到什麼」，看到的跟寫的一樣就代表成功。
- **技術主管**：可以直接看「三、給技術審閱者」，裡面有 API 操作、自動化測試與資安檢查的指令，每項都附上預期結果。

---

## 零、先用一分鐘了解這個產品

**要解決的問題**：小餐飲店的老闆常收到供應商傳來的 LINE 訊息「下週起雞蛋一箱漲到 195 元」。店裡有十幾道菜用到蛋，到底哪幾道菜開始虧錢、要漲多少，當下很難算出來。

**這個產品做的事**：把那則訊息貼上 → 系統整理出「食材／數量／新價格」→ 老闆逐筆確認 → 系統重算每道菜的成本，標出低於目標毛利的菜，並給出建議售價。

**看懂畫面需要的四個名詞**

| 名詞 | 意思 | 例子 |
|---|---|---|
| 食材成本 | 做一份菜要用掉多少錢的食材 | 雞胸凱薩沙拉一份用掉 $41.70 的食材 |
| 成本率 | 食材成本 ÷ 售價 | 41.70 ÷ 125 = 33.4% |
| 目標毛利 | 店家希望每道菜賺到的比例 | 示範店設定 65%，所以成本率不能超過 **35%** |
| 建議售價 | 讓成本率回到 35% 以內的最低售價，進位到 5 元 | 45.70 ÷ 0.35 = 130.6 → **$135** |

**一個重要的設計**：AI（或規則）只負責把文字整理成表格，**所有金額都由程式計算**，而且一定要使用者按下確認才會寫入資料庫。

---

## 一、啟動

### 1-1 你需要準備

| 方式 | 需要安裝 | 適合 |
|---|---|---|
| **A. Docker（建議）** | [Docker Desktop](https://www.docker.com/products/docker-desktop/) | 想一鍵跑起完整環境（含 MySQL） |
| B. 本機開發 | Java 17、Node.js 22.21+ 或 24.11+ | 想改程式、不想裝 Docker |

確認安裝成功（在終端機輸入）：

```bash
docker --version          # 方式 A：顯示版本號就可以
java -version             # 方式 B：要看到 17
node --version            # 方式 B：v22.21 以上或 v24.11 以上
```

### 1-2 方式 A：Docker（三個指令）

```bash
git clone https://github.com/AtayalLin/menu-margin-interview.git
cd menu-margin-interview
cp .env.example .env      # Windows PowerShell：copy .env.example .env
```

打開 `.env`，把 `DB_ROOT_PASSWORD`、`DB_PASSWORD` 改成任意字串（例如 `rootpass123`、`apppass123`），其他不用動。然後：

```bash
docker compose up --build
```

第一次會下載與編譯，大約需要 3～5 分鐘。看到類似下面的訊息就代表好了：

```
backend-1   | ... Started MenuMarginApiApplication in ... seconds
frontend-1  | Listening on http://0.0.0.0:3000
```

| 開啟 | 網址 |
|---|---|
| 網頁 | http://localhost:3000 |
| API 文件（Swagger） | http://localhost:8080/swagger-ui.html |

### 1-3 方式 B：本機開發（不需要 Docker 與 .env）

開兩個終端機：

```bash
# 終端機 1：後端（使用記憶體資料庫，每次啟動都是乾淨的示範資料）
cd backend
./mvnw spring-boot:run          # Windows：mvnw.cmd spring-boot:run

# 終端機 2：前端（等後端出現 Started 再啟動）
cd frontend
npm install
npm run dev
```

網址同上：網頁 http://localhost:3000，Swagger http://localhost:8080/swagger-ui.html。

### 1-4 啟動時常見的問題

| 狀況 | 原因 | 解法 |
|---|---|---|
| `Bind for 0.0.0.0:8080 failed: port is already allocated` | 電腦上有其他程式占用 8080 | 在 `.env` 加一行 `BACKEND_PORT=8081`，重新 `docker compose up`；Swagger 網址改成 8081。網頁仍然是 3000 |
| `port 3307 is already allocated` | 已經有一個 MySQL 用了 3307 | 停掉那個 MySQL，或修改 `docker-compose.yml` 中 db 的對外埠號 |
| 網頁打開一直轉圈或顯示「無法連線」 | 後端還沒啟動完成 | 等終端機出現 `Started MenuMarginApiApplication` 再重新整理 |
| 想從頭再演示一次 | 價格已經被上一次演示更新 | `docker compose down -v && docker compose up -d`（方式 B 則重新啟動後端） |

---

## 二、演示劇本（約 5 分鐘）

> 示範帳號：**demo ／ demo1234**（晨光早午餐，5 道菜、8 種食材）。另有 **other ／ demo1234**（巷口便當），用來證明兩家店的資料互相看不到。
> 開始前請確認是乾淨的資料（見 1-4 最後一列）。

### 步驟 1：登入，包含一次錯誤操作

| 動作 | 你會看到 | 證明了什麼 |
|---|---|---|
| 打開 http://localhost:3000 | 自動跳到登入頁。桌機左側是產品示意，右側是登入表單 | 沒登入不能進入系統 |
| 帳號、密碼都空白，直接按「登入」 | 欄位下方出現「請輸入帳號」「請輸入密碼」，**沒有送出請求** | 前端表單驗證 |
| 帳號 `demo`，密碼隨便打（例如 `wrong`），按「登入」 | 上方出現紅色「帳號或密碼錯誤」，密碼欄自動清空，游標回到密碼欄 | 錯誤操作與回復；錯誤訊息不透露是帳號還是密碼錯 |
| 密碼改成 `demo1234`，按「登入」 | 進入「毛利總覽」 | 回復後可以正常完成 |

![登入失敗](docs/screenshots/desktop-1-login-error.png)

### 步驟 2：看懂毛利總覽

| 你會看到 | 意思 |
|---|---|
| 上方三格摘要：菜色 5 道、低於目標 0 道、成本率上限 35.0% | 目前沒有任何菜在虧錢 |
| 綠色提示「所有菜色都在目標毛利內」 | 同上 |
| 每道菜一列：售價、食材成本、成本率、**量尺**、狀態 | 量尺上的黑色直線是 35% 上限；綠色長條是目前成本率，越靠近直線越危險 |

注意「培根蛋吐司」的成本率剛好是 35.0%，已經貼著上限，等一下它會因為蛋漲價而超過上限。

![毛利總覽](docs/screenshots/desktop-2-overview.png)

### 步驟 3：貼上供應商報價

| 動作 | 你會看到 | 證明了什麼 |
|---|---|---|
| 按紅色按鈕「貼上新報價」 | 上方出現三個步驟：貼上報價 → 確認明細 → 毛利結果 | 流程分成三步，確認一定在寫入之前 |
| 報價欄空白，直接按「解析報價」 | 出現「請貼上供應商的報價內容」，不送出 | 前端表單驗證 |
| 按「填入示範報價」 | 欄位填入：「老闆您好，下週起調整報價：雞胸肉 1公斤 210、雞蛋一箱30顆 195、鮮奶油 1L 300，其他品項不變，謝謝！」 | — |
| 按「解析報價」 | 按鈕轉圈（載入中），接著進入「確認明細」 | 載入中狀態 |

### 步驟 4：確認明細（可以修正、刪除、復原）

畫面會列出 3 張像收據的卡片，每張上方是**供應商的原文**，下方是系統整理出的「食材／進貨數量／新價格」，以及單位成本的漲幅（例如雞胸肉 +13.5%）。說明文字特別標出「**還沒有更新任何價格**」。

| 動作 | 你會看到 | 證明了什麼 |
|---|---|---|
| 按第 3 張卡片右上角的 × | 卡片消失，下方出現「已刪除一筆報價 ／ 復原」 | 刪除 |
| 6 秒內按「復原」 | 第 3 張卡片回到原位，改過的數字也保留 | 誤刪可以救回 |
| 把第 1 張卡片的「新價格」清空，按「確認並更新價格」 | 價格欄變紅，顯示「價格必須大於 0」，游標自動跳到這個欄位，**沒有更新任何價格** | 錯誤操作被擋下，並引導修正 |
| 把價格填回 `210`，再按「確認並更新價格」 | 進入「毛利結果」 | 修正後即可完成 |

![確認明細：欄位錯誤](docs/screenshots/desktop-3-confirm-error.png)

### 步驟 5：看毛利結果

| 你會看到 | 意思 |
|---|---|
| 標題「有 3 道菜要注意」與黃色提示 | 這次調價讓 3 道菜的成本率超過 35% |
| 低於目標的菜排在最前面，左側紅線、紅色斜紋量尺、「低於目標」印章 | 老闆第一眼就看到要處理的菜 |
| 成本率顯示「套用前 → 套用後」，量尺上的空心圓點是套用前的位置 | 看得出是這次調價造成的 |
| 建議售價：雞胸凱薩沙拉 $135、奶油雞肉義大利麵 $200、培根蛋吐司 $110 | 直接告訴老闆要漲到多少 |

再按「回到總覽」，總覽的摘要會變成「低於目標 3 道」，代表價格真的寫進資料庫了。

![毛利結果](docs/screenshots/desktop-4-result.png)

**數字是怎麼算出來的**（以雞胸凱薩沙拉為例，售價 $125）

| 項目 | 套用前 | 套用後 |
|---|---|---|
| 雞胸肉 120 g | 185 元/公斤 × 0.12 = 22.20 | 210 元/公斤 × 0.12 = 25.20（+3.00） |
| 雞蛋 1 個 | 165 元/30 個 = 5.50 | 195 元/30 個 = 6.50（+1.00） |
| 其他食材 | 14.00 | 14.00 |
| **食材成本** | **41.70** | **45.70** |
| **成本率** | 41.70 ÷ 125 = **33.4%** | 45.70 ÷ 125 = **36.6%**（超過 35%） |
| **建議售價** | — | 45.70 ÷ 0.35 = 130.6 → 進位到 5 元 = **$135** |

### 步驟 6：手機尺寸

1. 在 Chrome 或 Edge 按 `F12` 打開開發者工具，再按 `Ctrl + Shift + M`（Mac：`Cmd + Shift + M`）切換成手機模式，選 iPhone 12 Pro（390 × 844）。
2. 重新整理後再走一次步驟 2～5。

| 你會看到 | 為什麼這樣設計 |
|---|---|
| 表格變成一張張卡片，不需要左右捲動 | 老闆常在手機上看 LINE，順手就在手機上處理 |
| 確認明細的「確認並更新價格」固定在畫面底部 | 滑到哪一筆都按得到 |

| 總覽 | 確認明細 | 結果 |
|---|---|---|
| ![](docs/screenshots/mobile-2-overview.png) | ![](docs/screenshots/mobile-3-confirm-error.png) | ![](docs/screenshots/mobile-4-result.png) |

### 步驟 7（選做）：解析不出來或可疑的報價

回到「貼上新報價」，分別貼上下面的文字並按「解析報價」：

| 貼上的文字 | 你會看到 | 證明了什麼 |
|---|---|---|
| `松露醬 500g 1200` | 黃色警示「找不到對應的食材，請選擇正確的食材或移除這一筆」 | 不在店內食材清單的東西不會被亂對應 |
| `雞胸肉 1公斤 21`（少打一個 0） | 黃色警示「單位成本變動 -90.0%，幅度很大，請確認是否正確」（步驟 5 已把雞胸肉更新成 210，所以是和 210 比較） | 打錯字會被提醒 |
| `雞胸肉 1公斤 0` | 新價格空白，警示「解析不出價格，請手動輸入」 | 不合理的價格不會變成建議 |

這幾筆都只是「確認明細」，不按確認就不會改到價格。可以按「返回修改原文」離開。

---

## 三、給技術審閱者

### 3-1 用 Swagger 直接呼叫 API

前端透過 Nuxt 的 BFF 呼叫後端，token 存在 httpOnly cookie 裡，瀏覽器的 JavaScript 讀不到。想直接測試後端，可以用 Swagger：

1. 打開 http://localhost:8080/swagger-ui.html
2. 展開 `POST /api/auth/login` → **Try it out** → body 填入 `{"username":"demo","password":"demo1234"}` → **Execute**，複製回應中的 `token`。
3. 按頁面右上角的 **Authorize**，貼上 token（不需要加 `Bearer `）→ **Authorize** → **Close**。
4. 接著依序呼叫：

| API | 填入 | 預期結果 |
|---|---|---|
| `GET /api/dishes/margins` | — | 200，5 道菜與各自的成本率 |
| `POST /api/quotes/parse` | `{"text":"雞胸肉 1公斤 210"}` | 200，`quoteId` 與 `lines[0]`：雞胸肉、newPrice 210、unitCostChangePct 13.5 |
| `POST /api/quotes/{id}/apply` | id 填上一步的 `quoteId`；body `{"lines":[{"ingredientId":1,"purchaseQty":1000,"purchasePrice":210}]}` | 200，重算後的毛利 |
| 同一個 apply 再按一次 Execute | 同上 | **409** `QUOTE_ALREADY_APPLIED`「這張報價已經套用過了，不能重複套用」 |
| `POST /api/quotes/{id}/apply`（換一個新的 quoteId） | body 的 `purchasePrice` 改成 `-5` | **400** `VALIDATION_FAILED`，`errors` 中有 `lines[0].purchasePrice: 價格必須大於 0` |
| 用 `other` 帳號登入取得 token，重新 Authorize，對 demo 店的 quoteId 呼叫 apply | 同上 | **404**「找不到報價」，demo 店的價格不變（越權被擋下） |
| 按 Authorize → **Logout**，再呼叫 `GET /api/dishes/margins` | — | **401** |

所有錯誤都是 [RFC 9457 ProblemDetail](https://www.rfc-editor.org/rfc/rfc9457) 格式：`{ "status", "title"（錯誤代碼）, "detail"（給人看的訊息） }`，不會回傳堆疊或內部訊息。

> 用 curl 測試時：Windows 終端機直接在指令中打中文，可能不會以 UTF-8 送出，後端會回 400「Failed to read request」。請把 JSON 存成 UTF-8 檔案，改用 `--data-binary @檔名.json`，或直接用 Swagger。

### 3-2 自動化測試與檢查

| 指令 | 內容 | 預期結果 |
|---|---|---|
| `cd backend && ./mvnw test` | 計算、規則解析、AI 串接與輸出驗證、資料模型、核心流程 API（正常＋越權、重複套用、欄位驗證、偽造 token）、同時送出、SQL Injection、錯誤回應、日誌、API 文件 | `Tests run: 33, Failures: 0` |
| `cd frontend && npm test` | 表單驗證、站內導向、XSS、確認流程的狀態（含刪除後復原） | `Tests 12 passed` |
| `node scripts/security-check.mjs` | 需先 `docker compose up`，經過 BFF 像瀏覽器一樣檢查 14 項（cookie 屬性、CSRF、路徑穿越、重複套用等） | 14 行 `PASS` |
| `node scripts/secret-scan.mjs` | 用 `.env` 的真實值掃描整個 git 歷史，確認秘密沒有被提交 | 11 行 `PASS` |

> `security-check.mjs` 會套用一次示範報價，重跑前請先重置資料（`docker compose down -v && docker compose up -d`）。

### 3-3 程式從哪裡開始看

| 想看的東西 | 檔案 |
|---|---|
| 三步驟流程的畫面與狀態 | [frontend/app/pages/quotes/new.vue](frontend/app/pages/quotes/new.vue)、[frontend/app/stores/quote.ts](frontend/app/stores/quote.ts) |
| 毛利表格與成本率量尺 | [frontend/app/components/MarginTable.vue](frontend/app/components/MarginTable.vue)、[frontend/app/components/CostGauge.vue](frontend/app/components/CostGauge.vue) |
| BFF（token 放 httpOnly cookie、轉發 API） | [frontend/server/api/[...path].ts](frontend/server/api/[...path].ts)、[frontend/server/api/auth/login.post.ts](frontend/server/api/auth/login.post.ts) |
| 成本、成本率、建議售價的計算 | [backend/src/main/java/com/menumargin/service/MarginCalculator.java](backend/src/main/java/com/menumargin/service/MarginCalculator.java) |
| 解析 → 對應食材 → 警示 → 套用 | [backend/src/main/java/com/menumargin/service/QuoteService.java](backend/src/main/java/com/menumargin/service/QuoteService.java) |
| 店家隔離（只認 JWT 裡的 storeId） | [backend/src/main/java/com/menumargin/auth/CurrentStore.java](backend/src/main/java/com/menumargin/auth/CurrentStore.java) |
| 資料表與示範資料 | [backend/src/main/resources/db/migration/](backend/src/main/resources/db/migration/) |

### 3-4 切換成真實 AI（選做）

預設的 `AI_MODE=mock` 用規則解析，不需要金鑰就能完整操作。想試真實模型：

1. 到 [NVIDIA NIM](https://build.nvidia.com/) 申請免費的 API key。
2. 在 `.env` 設定 `AI_MODE=openai-compatible` 與 `AI_API_KEY=你的金鑰`（`.env` 已列入 `.gitignore`，不會被提交）。
3. `docker compose up -d --build backend`，確認 http://localhost:8080/api/health 顯示 `"aiMode":"openai-compatible"`。
4. 回到網頁貼上口語的報價，例如「老闆早～下禮拜開始蛋一箱三十顆要算您兩百一十元，鮮奶油一公升改成兩百九十五」。確認明細上方會顯示「AI 解析」。

規則解析抓不到這種口語與國字數字，AI 可以；兩者都要經過同一套伺服器驗證與使用者確認。實測紀錄見 [docs/ai-live-check-result.txt](docs/ai-live-check-result.txt)。

---

## 四、演示檢查清單

演示完可以對照這張表，確認每個功能都看過了：

- [ ] 未登入會被導向登入頁
- [ ] 空白送出 → 欄位錯誤；錯誤密碼 → 錯誤訊息 → 重新輸入後登入成功
- [ ] 總覽的摘要、量尺與狀態
- [ ] 報價空白 → 欄位錯誤；填入示範報價 → 解析（載入中）
- [ ] 確認明細：原文對照、刪除 → 復原、清空價格 → 欄位錯誤並跳到該欄 → 修正後送出
- [ ] 結果：3 道菜低於目標、套用前 → 套用後、建議售價 $135／$200／$110
- [ ] 回到總覽：低於目標 3 道（資料已寫入）
- [ ] 手機尺寸：卡片版面、底部固定的確認按鈕
- [ ] （技術）Swagger：重複套用 409、負數價格 400、別家店 404、登出後 401
- [ ] （技術）`./mvnw test` 33 個、`npm test` 12 個、`security-check` 14 項全部通過
