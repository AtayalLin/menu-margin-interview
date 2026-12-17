import type { BaseUnit } from '~~/shared/types/api'

export const unitLabel = (unit: BaseUnit | null | undefined) =>
  unit === 'G' ? 'g' : unit === 'ML' ? 'ml' : unit === 'PCS' ? '個' : ''

/** 金額；fractionDigits 固定小數位數（成本用 2 位，同一欄的數字才會對齊） */
export const money = (n: number | null | undefined, fractionDigits?: number) =>
  n == null
    ? '—'
    : `$${Number(n).toLocaleString('zh-TW', fractionDigits == null
      ? { maximumFractionDigits: 2 }
      : { minimumFractionDigits: fractionDigits, maximumFractionDigits: fractionDigits })}`

/** 進貨規格，例：1,000 g、30 個 */
export const packSize = (qty: number, unit: BaseUnit) => `${Number(qty).toLocaleString('zh-TW', { maximumFractionDigits: 3 })} ${unitLabel(unit)}`

/** 日期時間，依使用者的時區顯示，例：2026/12/17 上午10:30 */
const dateTimeFormat = new Intl.DateTimeFormat('zh-TW', { dateStyle: 'medium', timeStyle: 'short' })
export const dateTime = (iso: string | null | undefined) => (iso ? dateTimeFormat.format(new Date(iso)) : '—')

export const pct = (n: number | null | undefined) => (n == null ? '—' : `${Number(n).toFixed(1)}%`)
