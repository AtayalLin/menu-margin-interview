import type { Problem } from '~~/shared/types/api'

/** API 錯誤：code 對應後端的 title（例如 QUOTE_ALREADY_APPLIED），fieldErrors 是「欄位 → 訊息」 */
export class ApiError extends Error {
  constructor(
    public status: number,
    public code: string,
    message: string,
    public fieldErrors: Record<string, string> = {},
  ) {
    super(message)
  }
}

/**
 * 所有 API 呼叫都經過這裡：把各種失敗（後端錯誤、網路中斷）轉成同一種 ApiError，
 * 畫面只需要顯示 error.message；登入過期時導回登入頁。
 */
export async function apiFetch<T>(url: string, options: { method?: 'GET' | 'POST', body?: unknown } = {}): Promise<T> {
  try {
    return await $fetch<T>(url, { method: options.method ?? 'GET', body: options.body as Record<string, unknown> })
  } catch (e) {
    const err = e as { response?: { status?: number }, data?: Partial<Problem> }
    const status = err.response?.status ?? 0
    const problem = err.data ?? {}

    if (status === 401 && !url.startsWith('/api/auth/')) {
      useAuthStore().user = null
      await navigateTo({ path: '/login', query: { expired: '1' } })
    }
    throw new ApiError(
      status,
      problem.title ?? 'NETWORK_ERROR',
      problem.detail ?? (status ? '發生錯誤，請稍後再試' : '無法連線到伺服器，請檢查網路後再試'),
      problem.errors ?? {},
    )
  }
}
