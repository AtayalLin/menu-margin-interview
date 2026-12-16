import { z } from 'zod'

// 前端驗證：讓使用者立刻知道哪裡要改，少一次來回。
// 規則與後端一致（ParseQuoteRequest、ApplyQuoteRequest），但後端仍會再驗一次，前端驗證可以被繞過。

export const QUOTE_TEXT_MAX = 2000

export const quoteTextSchema = z.string()
  .trim()
  .min(1, '請貼上供應商的報價內容')
  .max(QUOTE_TEXT_MAX, `報價內容最多 ${QUOTE_TEXT_MAX} 字`)

export const confirmedLineSchema = z.object({
  ingredientId: z.number({ error: '請選擇食材' }).int().positive('請選擇食材'),
  purchaseQty: z.coerce.number({ error: '請輸入進貨數量' }).positive('進貨數量必須大於 0').max(100000, '進貨數量不合理'),
  purchasePrice: z.coerce.number({ error: '請輸入價格' }).positive('價格必須大於 0').max(1000000, '價格不合理'),
})

export interface EditableLine {
  ingredientId: number | null
  purchaseQty: number | string | null
  purchasePrice: number | string | null
}

/** 驗證確認畫面的所有明細；錯誤的 key 與後端相同（lines[0].purchasePrice），前後端錯誤可以顯示在同一處 */
export function validateLines(lines: EditableLine[]): Record<string, string> {
  const errors: Record<string, string> = {}
  const seen = new Set<number>()
  lines.forEach((line, i) => {
    const result = confirmedLineSchema.safeParse({
      ...line,
      purchaseQty: line.purchaseQty === '' ? null : line.purchaseQty,
      purchasePrice: line.purchasePrice === '' ? null : line.purchasePrice,
    })
    if (!result.success) {
      for (const issue of result.error.issues) {
        const key = `lines[${i}].${String(issue.path[0])}`
        errors[key] ??= issue.message
      }
    }
    if (line.ingredientId != null) {
      if (seen.has(line.ingredientId)) errors[`lines[${i}].ingredientId`] ??= '同一個食材只能出現一次'
      seen.add(line.ingredientId)
    }
  })
  return errors
}

/** 登入後的導向只允許站內路徑，避免 ?redirect=https://釣魚網站 這類開放式重新導向 */
export function safeRedirect(target: unknown): string {
  return typeof target === 'string' && target.startsWith('/') && !target.startsWith('//') && !target.includes('\\')
    ? target
    : '/'
}
