import type { SessionUser } from '~~/shared/types/api'

// 前端用來判斷是否已登入（token 本身不回傳）。cookie 到期後瀏覽器會自動刪除，這裡就會回 401。
export default defineEventHandler((event) => {
  const token = getCookie(event, TOKEN_COOKIE)
  const user = getCookie(event, USER_COOKIE)
  if (!token || !user) {
    setResponseStatus(event, 401)
    return { status: 401, title: 'UNAUTHENTICATED', detail: '請先登入' }
  }
  try {
    return JSON.parse(user) as SessionUser
  } catch {
    clearAuthCookies(event)
    setResponseStatus(event, 401)
    return { status: 401, title: 'UNAUTHENTICATED', detail: '請先登入' }
  }
})
