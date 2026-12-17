import { createVuetify } from 'vuetify'

// 色彩對應 assets/css/main.css 的 CSS 變數：墨綠為主色，番茄紅表示虧損，香草綠表示正常
export default defineNuxtPlugin((nuxtApp) => {
  const vuetify = createVuetify({
    ssr: false, // 與 nuxt.config 的 ssr: false 一致
    theme: {
      defaultTheme: 'menuMargin',
      themes: {
        menuMargin: {
          dark: false,
          colors: {
            background: '#f6f0e4',
            surface: '#fffdf8',
            primary: '#1f4a3a',
            secondary: '#5b625d',
            error: '#b9381f',
            warning: '#a86a00',
            success: '#2f6b45',
            info: '#35566e',
            'on-background': '#1d2320',
            'on-surface': '#1d2320',
          },
        },
      },
    },
    defaults: {
      VBtn: { rounded: 'sm', class: 'text-none font-weight-bold', style: 'letter-spacing: .04em' },
      VTextField: { variant: 'outlined', color: 'primary', bgColor: 'surface' },
      VTextarea: { variant: 'outlined', color: 'primary', bgColor: 'surface' },
      VSelect: { variant: 'outlined', color: 'primary', bgColor: 'surface' },
      VAlert: { rounded: 'sm' },
      VChip: { rounded: 'sm' },
    },
  })
  nuxtApp.vueApp.use(vuetify)
})
