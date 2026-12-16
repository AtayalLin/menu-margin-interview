import { describe, expect, it } from 'vitest'
import { quoteTextSchema, safeRedirect, validateLines } from '~/utils/validation'

describe('quoteTextSchema', () => {
  it('rejects empty and overly long text', () => {
    expect(quoteTextSchema.safeParse('   ').success).toBe(false)
    expect(quoteTextSchema.safeParse('x'.repeat(2001)).error?.issues[0]?.message).toBe('報價內容最多 2000 字')
    expect(quoteTextSchema.safeParse('雞胸肉 1公斤 210').success).toBe(true)
  })
})

describe('validateLines', () => {
  it('reports errors with the same keys as the backend', () => {
    const errors = validateLines([
      { ingredientId: null, purchaseQty: 1000, purchasePrice: 210 },
      { ingredientId: 2, purchaseQty: '', purchasePrice: -5 },
    ])
    expect(errors).toEqual({
      'lines[0].ingredientId': '請選擇食材',
      'lines[1].purchaseQty': '進貨數量必須大於 0',
      'lines[1].purchasePrice': '價格必須大於 0',
    })
  })

  it('rejects the same ingredient twice', () => {
    const errors = validateLines([
      { ingredientId: 1, purchaseQty: 1000, purchasePrice: 210 },
      { ingredientId: 1, purchaseQty: 1000, purchasePrice: 200 },
    ])
    expect(errors).toEqual({ 'lines[1].ingredientId': '同一個食材只能出現一次' })
  })

  it('accepts valid lines', () => {
    expect(validateLines([{ ingredientId: 1, purchaseQty: '1000', purchasePrice: '210' }])).toEqual({})
  })
})

describe('safeRedirect', () => {
  it('only allows in-site paths', () => {
    expect(safeRedirect('/quotes/new')).toBe('/quotes/new')
    expect(safeRedirect('https://evil.example')).toBe('/')
    expect(safeRedirect('//evil.example')).toBe('/')
    expect(safeRedirect('/\\evil.example')).toBe('/')
    expect(safeRedirect(undefined)).toBe('/')
  })
})
