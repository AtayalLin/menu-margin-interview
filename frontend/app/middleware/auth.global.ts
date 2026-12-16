// 未登入時導向登入頁。這只是使用者體驗：真正的權限檢查在後端，直接呼叫 API 一樣會被擋下。
export default defineNuxtRouteMiddleware(async (to) => {
  const auth = useAuthStore()
  if (!auth.checked) await auth.fetchMe()

  if (to.path === '/login') {
    return auth.user ? navigateTo(safeRedirect(to.query.redirect)) : undefined
  }
  if (!auth.user) {
    return navigateTo({ path: '/login', query: { redirect: to.fullPath } })
  }
})
