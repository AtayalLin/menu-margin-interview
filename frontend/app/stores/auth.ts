import { defineStore } from 'pinia'
import type { SessionUser } from '~~/shared/types/api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: null as SessionUser | null,
    checked: false, // 是否已向伺服器確認過登入狀態（重新整理頁面後需要確認一次）
  }),
  actions: {
    async fetchMe() {
      try {
        this.user = await apiFetch<SessionUser>('/api/auth/me')
      } catch {
        this.user = null
      } finally {
        this.checked = true
      }
    },
    async login(username: string, password: string) {
      this.user = await apiFetch<SessionUser>('/api/auth/login', { method: 'POST', body: { username, password } })
    },
    async logout() {
      await apiFetch('/api/auth/logout', { method: 'POST', body: {} }).catch(() => {})
      this.user = null
      useQuoteStore().reset()
    },
  },
})
