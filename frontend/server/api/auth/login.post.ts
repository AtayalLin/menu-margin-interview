import type { SessionUser } from '~~/shared/types/api'

// 登入：轉送帳密給 Spring Boot，成功後把 JWT 存進 httpOnly cookie，回應中不包含 token
export default defineEventHandler(async (event) => {
  const body = await readRawBody(event)
  let res: Response
  try {
    res = await fetch(backendUrl(event, '/api/auth/login'), {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body,
    })
  } catch {
    return backendUnavailable(event)
  }

  const data = await res.json()
  if (!res.ok) {
    setResponseStatus(event, res.status)
    return data
  }

  const user: SessionUser = { displayName: data.displayName, storeName: data.storeName }
  setAuthCookies(event, data.token, user, data.expiresAt)
  return user
})
