<script setup lang="ts">
// 登入頁：前端先檢查必填，錯誤帳密由後端回覆；送出中按鈕停用，避免重複送出
const auth = useAuthStore()
const route = useRoute()

const username = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')
const touched = ref(false)

const usernameError = computed(() => (touched.value && !username.value.trim() ? '請輸入帳號' : ''))
const passwordError = computed(() => (touched.value && !password.value ? '請輸入密碼' : ''))

async function submit() {
  touched.value = true
  if (usernameError.value || passwordError.value) return
  loading.value = true
  error.value = ''
  try {
    await auth.login(username.value.trim(), password.value)
    await navigateTo(safeRedirect(route.query.redirect))
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : '登入失敗，請稍後再試'
    password.value = ''
    touched.value = false // 清空密碼是為了重新輸入，不是使用者漏填，不顯示「請輸入密碼」
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <v-card max-width="420" class="mx-auto mt-sm-10 pa-2" variant="flat" border>
    <v-card-title class="text-h6">登入</v-card-title>
    <v-card-subtitle class="text-wrap">貼上供應商報價，30 秒知道哪些菜在虧錢</v-card-subtitle>
    <v-card-text>
      <v-alert v-if="route.query.expired" type="info" variant="tonal" density="compact" class="mb-4">
        登入已過期，請重新登入
      </v-alert>
      <v-alert v-if="error" type="error" variant="tonal" density="compact" class="mb-4" :text="error" />

      <v-form @submit.prevent="submit">
        <v-text-field v-model="username" label="帳號" autocomplete="username" :error-messages="usernameError" />
        <v-text-field
          v-model="password"
          label="密碼"
          type="password"
          autocomplete="current-password"
          :error-messages="passwordError"
        />
        <v-btn type="submit" color="teal-darken-3" block size="large" :loading="loading">登入</v-btn>
      </v-form>

      <p class="text-caption text-medium-emphasis mt-4">示範帳號：demo ／ demo1234（資料皆為虛構）</p>
    </v-card-text>
  </v-card>
</template>
