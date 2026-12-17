// 與後端 DTO（backend/src/main/java/com/menumargin/web/dto）對應的型別

export type BaseUnit = 'G' | 'ML' | 'PCS'

export interface SessionUser {
  displayName: string
  storeName: string
}

export interface DishMargin {
  id: number
  name: string
  price: number
  cost: number
  costRatioPct: number
  previousCostRatioPct: number | null
  belowTarget: boolean
  suggestedPrice: number | null
}

export interface MarginReport {
  storeName: string
  targetMarginPct: number
  maxCostRatioPct: number
  dishes: DishMargin[]
}

export interface Ingredient {
  id: number
  name: string
  baseUnit: BaseUnit
  purchaseQty: number
  purchasePrice: number
  updatedAt: string // 價格最後更新時間（ISO 8601）
}

export interface SuggestedLine {
  lineNo: number
  sourceText: string
  mentionedName: string | null
  ingredientId: number | null
  ingredientName: string | null
  baseUnit: BaseUnit | null
  currentQty: number | null
  currentPrice: number | null
  newQty: number | null
  newPrice: number | null
  unitCostChangePct: number | null
  warnings: string[]
}

export interface QuoteSuggestion {
  quoteId: number
  parser: string
  lines: SuggestedLine[]
}

export interface ConfirmedLine {
  ingredientId: number
  purchaseQty: number
  purchasePrice: number
  lineNo?: number // 對應解析建議的第幾筆，後端用來統計被修正的筆數
}

/** 後端與 BFF 統一的錯誤格式（RFC 9457 Problem Details） */
export interface Problem {
  status: number
  title: string
  detail: string
  errors?: Record<string, string>
}
