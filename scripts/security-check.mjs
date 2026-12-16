// 資安與核心流程檢查：像瀏覽器一樣經過 Nuxt BFF（用 cookie 登入）呼叫 API，逐項印出 PASS／FAIL。
// 需要 Node.js 18+，不需安裝套件。用法（先 docker compose up）：node scripts/security-check.mjs [http://localhost:3000]
// 建議在全新資料庫執行（docker compose down -v && docker compose up -d），套用前後的數字才會與 README 相同。
const base = process.argv[2] ?? 'http://localhost:3000'
let cookie = ''
const call = async (path, { method = 'GET', body, headers = {} } = {}) => {
  const res = await fetch(base + path, {
    method,
    headers: { ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}), ...(cookie ? { cookie } : {}), ...headers },
    body: body === undefined ? undefined : typeof body === 'string' ? body : JSON.stringify(body),
    redirect: 'manual',
  })
  const set = res.headers.getSetCookie()
  if (set.length) cookie = set.map(c => c.split(';')[0]).filter(c => !c.endsWith('=')).join('; ')
  const text = await res.text()
  return { status: res.status, set, text, json: (() => { try { return JSON.parse(text) } catch { return null } })() }
}
const check = (label, ok, extra = '') => {
  console.log(ok ? 'PASS' : 'FAIL', label, extra)
  if (!ok) process.exitCode = 1 // 任何一項失敗就以非 0 結束，可放進 CI
}

const unauth = await call('/api/dishes/margins')
check('未登入呼叫 API → 401', unauth.status === 401)

const bad = await call('/api/auth/login', { method: 'POST', body: { username: 'demo', password: 'x' } })
check('錯誤密碼 → 401 帳號或密碼錯誤', bad.status === 401 && bad.json?.detail === '帳號或密碼錯誤')

const login = await call('/api/auth/login', { method: 'POST', body: { username: 'demo', password: 'demo1234' } })
check('登入成功', login.status === 200, login.text)
check('登入回應不含 token', !login.text.includes('token') && !login.text.includes('eyJ'))
check('cookie 為 HttpOnly + SameSite=Strict', login.set.every(c => /HttpOnly/i.test(c) && /SameSite=Strict/i.test(c)))

const me = await call('/api/auth/me')
check('重新整理後仍為登入狀態', me.status === 200 && me.json?.storeName?.includes('晨光'))

const margins = await call('/api/dishes/margins')
check('毛利總覽', margins.status === 200 && margins.json?.dishes?.length === 5)

const form = await call('/api/quotes/parse', { method: 'POST', body: 'text=x', headers: { 'Content-Type': 'application/x-www-form-urlencoded' } })
check('非 JSON 的寫入請求 → 415（CSRF 防護）', form.status === 415)

const traversal = await call('/api/..%2F..%2Fv3%2Fapi-docs')
check('路徑穿越 → 400', traversal.status === 400, String(traversal.status))

const s = await call('/api/quotes/parse', { method: 'POST', body: { text: '老闆您好，下週起調整報價：雞胸肉 1公斤 210、雞蛋一箱30顆 195、鮮奶油 1L 300，其他品項不變，謝謝！' } })
check('解析報價 → 3 筆', s.json?.lines?.length === 3)

const lines = s.json.lines.map(l => ({ ingredientId: l.ingredientId, purchaseQty: l.newQty, purchasePrice: l.newPrice }))
const r = await call(`/api/quotes/${s.json.quoteId}/apply`, { method: 'POST', body: { lines } })
const below = r.json?.dishes?.filter(d => d.belowTarget).map(d => `${d.name}→${d.suggestedPrice}`)
check('套用後 3 道菜低於目標', below?.length === 3, below?.join('、'))

const again = await call(`/api/quotes/${s.json.quoteId}/apply`, { method: 'POST', body: { lines } })
check('重複套用 → 409', again.status === 409 && again.json?.title === 'QUOTE_ALREADY_APPLIED')

const saved = cookie
cookie = 'mm_token=forged.token.value; mm_user={"displayName":"x","storeName":"x"}'
const forged = await call('/api/dishes/margins')
check('偽造 cookie → 401', forged.status === 401)
cookie = saved

await call('/api/auth/logout', { method: 'POST', body: {} })
cookie = ''
check('登出後呼叫 API → 401', (await call('/api/dishes/margins')).status === 401)

