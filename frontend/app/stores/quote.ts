import { defineStore } from 'pinia'
import type { EditableLine } from '~/utils/validation'
import type { ConfirmedLine, Ingredient, MarginReport, QuoteSuggestion, SuggestedLine } from '~~/shared/types/api'

export interface ConfirmLine extends EditableLine {
  key: number
  source: SuggestedLine
}

export type QuoteStep = 'input' | 'confirm' | 'result'

/**
 * 「貼上報價 → 確認 → 結果」三個步驟的狀態集中在這裡，頁面與元件只負責顯示。
 * 確認畫面可以改食材、數量、價格，也可以刪除整筆；送出的是使用者改過的值，不是解析器的原始建議。
 */
export const useQuoteStore = defineStore('quote', {
  state: () => ({
    step: 'input' as QuoteStep,
    text: '',
    suggestion: null as QuoteSuggestion | null,
    lines: [] as ConfirmLine[],
    lastRemoved: null as { line: ConfirmLine, index: number } | null, // 讓「刪除」可以復原
    ingredients: [] as Ingredient[],
    result: null as MarginReport | null,
    loading: false,
    error: null as ApiError | null,
    fieldErrors: {} as Record<string, string>,
  }),
  actions: {
    async parse() {
      const check = quoteTextSchema.safeParse(this.text)
      if (!check.success) {
        this.fieldErrors = { text: check.error.issues[0]!.message }
        return
      }
      await this.run(async () => {
        const [suggestion, ingredients] = await Promise.all([
          apiFetch<QuoteSuggestion>('/api/quotes/parse', { method: 'POST', body: { text: check.data } }),
          this.ingredients.length ? Promise.resolve(this.ingredients) : apiFetch<Ingredient[]>('/api/ingredients'),
        ])
        this.suggestion = suggestion
        this.ingredients = ingredients
        this.lines = suggestion.lines.map(l => ({
          key: l.lineNo,
          source: l,
          ingredientId: l.ingredientId,
          purchaseQty: l.newQty,
          purchasePrice: l.newPrice,
        }))
        this.step = 'confirm'
      })
    },

    removeLine(key: number) {
      const index = this.lines.findIndex(l => l.key === key)
      if (index < 0) return
      this.lastRemoved = { line: this.lines[index]!, index }
      this.lines = this.lines.filter(l => l.key !== key)
      this.fieldErrors = {}
    },

    /** 復原最近一次刪除的那一筆，放回原本的位置（使用者改過的數字也保留） */
    undoRemove() {
      if (!this.lastRemoved) return
      const { line, index } = this.lastRemoved
      this.lines.splice(Math.min(index, this.lines.length), 0, line)
      this.lastRemoved = null
      this.fieldErrors = {}
    },

    async apply() {
      if (!this.suggestion) return
      if (this.lines.length === 0) {
        this.error = new ApiError(0, 'NO_LINES', '沒有要套用的報價，請返回重新貼上')
        return
      }
      this.fieldErrors = validateLines(this.lines)
      if (Object.keys(this.fieldErrors).length) return

      const body: { lines: ConfirmedLine[] } = {
        lines: this.lines.map(l => ({
          ingredientId: l.ingredientId!,
          purchaseQty: Number(l.purchaseQty),
          purchasePrice: Number(l.purchasePrice),
          lineNo: l.key, // key 就是解析建議的序號
        })),
      }
      await this.run(async () => {
        this.result = await apiFetch<MarginReport>(`/api/quotes/${this.suggestion!.quoteId}/apply`, { method: 'POST', body })
        this.step = 'result'
      })
    },

    backToInput() {
      this.step = 'input'
      this.error = null
      this.fieldErrors = {}
    },

    reset() {
      this.$reset()
    },

    /** 共用的載入中／錯誤處理：後端回傳的欄位錯誤會顯示在對應欄位 */
    async run(task: () => Promise<void>) {
      this.loading = true
      this.error = null
      this.fieldErrors = {}
      try {
        await task()
      } catch (e) {
        if (e instanceof ApiError) {
          this.error = e
          this.fieldErrors = e.fieldErrors
        } else {
          throw e
        }
      } finally {
        this.loading = false
      }
    },
  },
})
