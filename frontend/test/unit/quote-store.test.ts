import { beforeEach, describe, expect, it } from 'vitest'
import { registerEndpoint } from '@nuxt/test-utils/runtime'
import { createPinia, setActivePinia } from 'pinia'
import { useQuoteStore } from '~/stores/quote'
import type { Ingredient, QuoteSuggestion } from '~~/shared/types/api'

// 用 registerEndpoint 模擬 API 回應，只測前端狀態的轉換，不需要啟動後端

const suggestion: QuoteSuggestion = {
  quoteId: 7,
  parser: '規則解析（示範模式）',
  lines: [{
    lineNo: 1, sourceText: '雞胸肉 1公斤 210', mentionedName: '雞胸肉', ingredientId: 1, ingredientName: '雞胸肉',
    baseUnit: 'G', currentQty: 1000, currentPrice: 185, newQty: 1000, newPrice: 210, unitCostChangePct: 13.5, warnings: [],
  }],
}
const ingredients: Ingredient[] = [{ id: 1, name: '雞胸肉', baseUnit: 'G', purchaseQty: 1000, purchasePrice: 185 }]

registerEndpoint('/api/quotes/parse', { method: 'POST', handler: () => suggestion })
registerEndpoint('/api/ingredients', () => ingredients)
let lastApplyBody: { lines: { lineNo?: number }[] } | null = null
registerEndpoint('/api/quotes/7/apply', {
  method: 'POST',
  handler: async (event) => {
    const { readBody } = await import('h3') // 頂層 import 會早於 Nuxt 測試環境載入
    lastApplyBody = await readBody(event)
    event.node.res.statusCode = 409
    return { status: 409, title: 'QUOTE_ALREADY_APPLIED', detail: '這張報價已經套用過了，不能重複套用' }
  },
})

describe('quote store', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('does not call the API when the text is empty', async () => {
    const quote = useQuoteStore()
    await quote.parse()
    expect(quote.fieldErrors.text).toBe('請貼上供應商的報價內容')
    expect(quote.step).toBe('input')
  })

  it('moves to the confirm step with editable lines', async () => {
    const quote = useQuoteStore()
    quote.text = '雞胸肉 1公斤 210'
    await quote.parse()

    expect(quote.step).toBe('confirm')
    expect(quote.lines).toHaveLength(1)
    expect(quote.lines[0]).toMatchObject({ ingredientId: 1, purchaseQty: 1000, purchasePrice: 210 })
    expect(quote.ingredients).toHaveLength(1)
  })

  it('stops before calling the API when a line is invalid', async () => {
    const quote = useQuoteStore()
    quote.text = '雞胸肉 1公斤 210'
    await quote.parse()
    quote.lines[0]!.purchasePrice = 0

    await quote.apply()
    expect(quote.fieldErrors['lines[0].purchasePrice']).toBe('價格必須大於 0')
    expect(quote.step).toBe('confirm')
  })

  it('keeps the user on the confirm step and exposes the error code on 409', async () => {
    const quote = useQuoteStore()
    quote.text = '雞胸肉 1公斤 210'
    await quote.parse()

    await quote.apply()
    expect(quote.step).toBe('confirm')
    expect(quote.error?.code).toBe('QUOTE_ALREADY_APPLIED')
    expect(quote.loading).toBe(false)
    // 每筆都帶上對應的解析序號，後端才能統計「被修正的筆數」（Q5 指標）
    expect(lastApplyBody?.lines[0]?.lineNo).toBe(1)
  })
})

describe('quote store – undo remove', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('restores a removed line at its original position (with any edits kept)', async () => {
    const quote = useQuoteStore()
    quote.text = '雞胸肉 1公斤 210'
    await quote.parse()
    quote.lines.push({ ...quote.lines[0]!, key: 2 })
    quote.lines[0]!.purchasePrice = 205

    quote.removeLine(1)
    expect(quote.lines.map(l => l.key)).toEqual([2])
    expect(quote.lastRemoved?.line.key).toBe(1)

    quote.undoRemove()
    expect(quote.lines.map(l => l.key)).toEqual([1, 2])
    expect(quote.lines[0]!.purchasePrice).toBe(205)
    expect(quote.lastRemoved).toBeNull()
  })
})
