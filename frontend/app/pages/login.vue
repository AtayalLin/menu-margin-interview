<script setup lang="ts">
// 登入頁：前端先檢查必填，錯誤帳密由後端回覆；送出中按鈕停用，避免重複送出
const auth = useAuthStore()
const route = useRoute()

const username = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')
const touched = ref(false)
const usernameInput = ref<{ focus: () => void } | null>(null)
const passwordInput = ref<{ focus: () => void } | null>(null)

const usernameError = computed(() => (touched.value && !username.value.trim() ? '請輸入帳號' : ''))
const passwordError = computed(() => (touched.value && !password.value ? '請輸入密碼' : ''))

async function submit() {
  touched.value = true
  if (usernameError.value) return usernameInput.value?.focus()
  if (passwordError.value) return passwordInput.value?.focus()
  loading.value = true
  error.value = ''
  try {
    await auth.login(username.value.trim(), password.value)
    await navigateTo(safeRedirect(route.query.redirect))
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : '登入失敗，請稍後再試'
    password.value = ''
    touched.value = false // 清空密碼是為了重新輸入，不是使用者漏填，不顯示「請輸入密碼」
    passwordInput.value?.focus()
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login">
    <!-- 左側：產品在做什麼（桌機才顯示，純示意） -->
    <section class="story d-none d-md-flex" aria-label="產品示意">
      <p class="mm-eyebrow">供應商傳來的訊息</p>
      <div class="bubble mm-rise" style="--i: 1">
        老闆您好，下週起調整報價：雞胸肉 1公斤 210、雞蛋一箱30顆 195、鮮奶油 1L 300，謝謝！
      </div>
      <div class="arrow mm-rise" style="--i: 2" aria-hidden="true">
        <v-icon icon="mdi-arrow-down" />
        <span class="mm-num">貼上 → 確認 → 重算</span>
      </div>
      <div class="mm-ticket mm-ticket--torn receipt mm-rise" style="--i: 3">
        <div class="receipt__row receipt__row--below">
          <span>雞胸凱薩沙拉</span>
          <span class="mm-num">33.4% → <strong>36.6%</strong></span>
        </div>
        <div class="receipt__row receipt__row--below">
          <span>奶油雞肉義大利麵</span>
          <span class="mm-num">34.7% → <strong>38.1%</strong></span>
        </div>
        <hr class="mm-double-rule my-2">
        <div class="receipt__row">
          <span>建議售價</span>
          <span class="mm-num receipt__suggest">$135 ・ $200</span>
        </div>
      </div>
      <p class="mm-display story__title mm-rise" style="--i: 4">
        蛋又漲了？<br>貼上報價，馬上知道哪幾道菜在虧錢。
      </p>
    </section>

    <!-- 右側：登入表單 -->
    <section class="form-side">
      <div class="mm-ticket form-card mm-rise">
        <p class="mm-eyebrow mb-1">歡迎回來</p>
        <h1 class="mm-display text-h4 mb-1">登入</h1>
        <p class="text-body-2 text-medium-emphasis mb-5">貼上供應商報價，馬上知道哪些菜在虧錢</p>

        <div aria-live="polite">
          <v-alert v-if="route.query.expired" type="info" variant="tonal" density="compact" class="mb-4">
            登入已過期，請重新登入
          </v-alert>
          <v-alert v-if="error" type="error" variant="tonal" density="compact" class="mb-4" :text="error" />
        </div>

        <v-form @submit.prevent="submit">
          <v-text-field
            ref="usernameInput"
            v-model="username"
            label="帳號"
            name="username"
            autocomplete="username"
            spellcheck="false"
            autocapitalize="off"
            prepend-inner-icon="mdi-account-outline"
            :error-messages="usernameError"
            class="mb-1"
          />
          <v-text-field
            ref="passwordInput"
            v-model="password"
            label="密碼"
            name="password"
            type="password"
            autocomplete="current-password"
            prepend-inner-icon="mdi-lock-outline"
            :error-messages="passwordError"
            class="mb-2"
          />
          <v-btn type="submit" color="primary" block size="x-large" :loading="loading">登入</v-btn>
        </v-form>

        <p class="demo-hint">
          <v-icon icon="mdi-information-outline" size="16" aria-hidden="true" />
          示範帳號：<span class="mm-num">demo ／ demo1234</span>（資料皆為虛構）
        </p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login {
  display: grid;
  grid-template-columns: 1fr;
  gap: 40px;
  align-items: center;
  min-height: calc(100dvh - 140px);
}
@media (min-width: 960px) {
  .login {
    grid-template-columns: 1.1fr 0.9fr;
  }
}
.story {
  flex-direction: column;
  gap: 14px;
  max-width: 460px;
}
.bubble {
  position: relative;
  align-self: flex-start;
  max-width: 92%;
  padding: 12px 16px;
  background: #fff;
  border: 1px solid var(--mm-rule);
  border-radius: 16px 16px 16px 4px;
  line-height: 1.7;
  box-shadow: 0 8px 20px -16px rgba(29, 35, 32, 0.5);
}
.arrow {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--mm-ink-soft);
  font-size: 0.8rem;
  padding-left: 12px;
}
.receipt {
  padding: 14px 18px;
  transform: rotate(-1deg);
}
.receipt__row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 3px 0;
}
.receipt__row--below strong {
  color: var(--mm-tomato);
}
.receipt__suggest {
  color: var(--mm-tomato);
  font-weight: 600;
}
.story__title {
  font-size: 1.6rem;
  line-height: 1.45;
  margin-top: 8px;
}
.form-side {
  display: flex;
  justify-content: center;
}
.form-card {
  width: 100%;
  max-width: 420px;
  padding: 28px 28px 20px;
}
.demo-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  margin: 18px 0 0;
  padding-top: 14px;
  border-top: 1px dashed var(--mm-rule);
  font-size: 0.8rem;
  color: var(--mm-ink-soft);
}
@media (max-width: 599px) {
  .login {
    min-height: auto;
    padding-top: 8px;
  }
  .form-card {
    padding: 22px 18px 16px;
  }
}
</style>
