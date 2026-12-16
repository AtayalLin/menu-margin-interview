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

export const pct = (n: number | null | undefined) => (n == null ? '—' : `${Number(n).toFixed(1)}%`)
