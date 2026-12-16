import type { H3Event } from 'h3'
import type { SessionUser } from '~~/shared/types/api'

// 登入狀態存在兩個 httpOnly cookie：前端 JS 讀不到 token，XSS 也偷不走。
// SameSite=Strict：其他網站發起的請求不會帶上這些 cookie，防止 CSRF。
export const TOKEN_COOKIE = 'mm_token'
export const USER_COOKIE = 'mm_user'

export function setAuthCookies(event: H3Event, token: string, user: SessionUser, expiresAt: string) {
  const options = {
    httpOnly: true,
    sameSite: 'strict' as const,
    secure: getRequestURL(event).protocol === 'https:', // 部署在 HTTPS 時只透過加密連線傳送
    path: '/',
    maxAge: Math.max(0, Math.floor((Date.parse(expiresAt) - Date.now()) / 1000)), // 與 JWT 同時到期
  }
  setCookie(event, TOKEN_COOKIE, token, options)
  setCookie(event, USER_COOKIE, JSON.stringify(user), options)
}

export function clearAuthCookies(event: H3Event) {
  deleteCookie(event, TOKEN_COOKIE, { path: '/' })
  deleteCookie(event, USER_COOKIE, { path: '/' })
}

export function backendUrl(event: H3Event, path: string) {
  return `${useRuntimeConfig(event).apiBase}${path}`
}

/** 後端連不上時回傳與後端相同格式（ProblemDetail）的錯誤，前端只需處理一種格式 */
export function backendUnavailable(event: H3Event) {
  setResponseStatus(event, 502)
  return { status: 502, title: 'BACKEND_UNAVAILABLE', detail: '伺服器暫時無法連線，請稍後再試' }
}
