import { describe, expect, it } from 'vitest'
import { mountSuspended, registerEndpoint } from '@nuxt/test-utils/runtime'
import IngredientsPage from '~/pages/ingredients.vue'
import type { Ingredient } from '~~/shared/types/api'

// 「我的食材」：唯讀清單。店家看得到目前的進貨規格、價格與最後更新時間，但沒有任何編輯功能（PROPOSAL Q3）
const recent = new Date().toISOString()
const ingredients: Ingredient[] = [
  { id: 1, name: '雞胸肉', baseUnit: 'G', purchaseQty: 1000, purchasePrice: 210, updatedAt: recent },
  { id: 2, name: '<img src=x onerror="alert(1)">雞蛋', baseUnit: 'PCS', purchaseQty: 30, purchasePrice: 165, updatedAt: '2026-12-01T00:00:00Z' },
]
registerEndpoint('/api/ingredients', () => ingredients)

describe('ingredients page', () => {
  it('lists each ingredient with its pack size, price and last update, read-only', async () => {
    const page = await mountSuspended(IngredientsPage)
    await new Promise(r => setTimeout(r, 50))
    const text = page.text()

    expect(text).toContain('雞胸肉')
    expect(text).toContain('1,000 g')
    expect(text).toContain('$210')
    expect(text).toContain('30 個')
    expect(text).toContain('最近更新') // 7 天內更新過的價格會標示出來
    expect(text).toContain('回到毛利總覽')
    // 純文字輸出（XSS），而且沒有任何可以修改的欄位
    expect(page.find('img').exists()).toBe(false)
    expect(page.find('input').exists()).toBe(false)
  })
})
