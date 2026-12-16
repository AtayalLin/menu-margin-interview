// 檢查 .env 裡的秘密有沒有出現在 git 歷史或被追蹤的檔案中（簡報第 7 頁共同底線）。
// 只印出「有／沒有」，不印出秘密本身。用法：node scripts/secret-scan.mjs
import { readFileSync } from 'node:fs'
import { execSync } from 'node:child_process'

const env = Object.fromEntries(
  readFileSync('.env', 'utf8').split(/\r?\n/)
    .filter(l => /^[A-Z_]+=.+/.test(l))
    .map(l => [l.slice(0, l.indexOf('=')), l.slice(l.indexOf('=') + 1)])
)
const history = execSync('git log -p --all', { maxBuffer: 1 << 28 }).toString()
const tracked = execSync('git ls-files').toString().split('\n').filter(Boolean)
  .map(f => { try { return readFileSync(f, 'utf8') } catch { return '' } }).join('\n')

let failed = false
const report = (name, found) => {
  console.log(`${found ? 'FAIL' : 'PASS'} ${name}`)
  if (found) failed = true
}

console.log(`commit 數：${execSync('git rev-list --all --count').toString().trim()}`)
for (const key of ['AI_API_KEY', 'JWT_SECRET', 'DB_PASSWORD', 'DB_ROOT_PASSWORD']) {
  const value = env[key]
  if (!value || value.length < 8) { console.log(`SKIP ${key}（未設定）`); continue }
  report(`${key} 不在 git 歷史中`, history.includes(value))
  report(`${key} 不在追蹤的檔案中`, tracked.includes(value))
}
report('沒有任何 NVIDIA 金鑰格式（nvapi-）的字串', /nvapi-[A-Za-z0-9_-]{20,}/.test(history + tracked))
report('.env 被 .gitignore 忽略', !execSync('git check-ignore .env || true').toString().includes('.env'))
// 正向對照：確認搜尋本身有效
report('正向對照：已知字串 MenuMargin 可以在歷史中找到', !history.includes('MenuMargin'))

process.exitCode = failed ? 1 : 0
