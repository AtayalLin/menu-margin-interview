// BFF 代理：瀏覽器只呼叫同源的 /api/**，由 Nuxt server 轉發到 Spring Boot。
// - 後端位址只存在 server 端設定，瀏覽器看不到，也不需要開 CORS。
// - JWT 從 httpOnly cookie 取出、加到 Authorization 標頭；瀏覽器的 cookie 不會轉送給後端。
// - 授權判斷（能不能看、能不能改）全部由後端完成，這裡只負責帶上身分。
export default defineEventHandler(async (event) => {
  const method = event.method
  const contentType = getRequestHeader(event, 'content-type') ?? ''

  // 會修改資料的請求只接受 JSON：跨站的 HTML 表單無法送出 application/json（多一層 CSRF 防護）
  if (!['GET', 'HEAD'].includes(method) && !contentType.startsWith('application/json')) {
    setResponseStatus(event, 415)
    return { status: 415, title: 'UNSUPPORTED_MEDIA_TYPE', detail: '只接受 JSON 格式' }
  }

  const path = getRouterParam(event, 'path') ?? ''
  // 擋下路徑穿越：「/api/..%2F..%2Fxxx」解碼後會跳出 /api，轉發到後端的其他路徑
  if (path.split('/').some(seg => seg === '..' || seg === '.')) {
    setResponseStatus(event, 400)
    return { status: 400, title: 'BAD_PATH', detail: '路徑不正確' }
  }
  const token = getCookie(event, TOKEN_COOKIE)
  let res: Response
  try {
    res = await fetch(backendUrl(event, `/api/${path}${getRequestURL(event).search}`), {
      method,
      headers: {
        accept: 'application/json',
        ...(contentType ? { 'content-type': contentType } : {}),
        ...(token ? { authorization: `Bearer ${token}` } : {}),
      },
      body: ['GET', 'HEAD'].includes(method) ? undefined : await readRawBody(event),
    })
  } catch {
    return backendUnavailable(event)
  }

  if (res.status === 401) clearAuthCookies(event) // token 過期或無效：清掉 cookie，前端導回登入頁
  setResponseStatus(event, res.status)
  setResponseHeader(event, 'content-type', res.headers.get('content-type') ?? 'application/json')
  return res.status === 401 && !(await res.clone().text())
    ? { status: 401, title: 'UNAUTHENTICATED', detail: '登入已過期，請重新登入' }
    : await res.text()
})
