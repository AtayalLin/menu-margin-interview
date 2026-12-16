import { createVuetify } from 'vuetify'

export default defineNuxtPlugin((nuxtApp) => {
  const vuetify = createVuetify({
    ssr: false, // 與 nuxt.config 的 ssr: false 一致
    theme: { defaultTheme: 'light' },
  })
  nuxtApp.vueApp.use(vuetify)
})
