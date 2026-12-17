import vuetify, { transformAssetUrls } from 'vite-plugin-vuetify'

export default defineNuxtConfig({
  compatibilityDate: '2026-11-01',
  devtools: { enabled: false },

  // 取捨：這是登入後才能使用的工具，沒有 SEO 需求，採 SPA 模式（不做伺服器端渲染）。
  // 好處是登入狀態只在瀏覽器與 BFF 之間處理，不必在 SSR 時轉送 cookie、也沒有 hydration 不一致的問題；
  // 代價是首次載入要等 JS 下載完才看到畫面。Nuxt server 仍保留，負責 /api 的 BFF 代理。
  ssr: false,

  modules: [
    '@pinia/nuxt',
    (_options, nuxt) => {
      nuxt.hooks.hook('vite:extendConfig', (config) => {
        config.plugins!.push(vuetify({ autoImport: true }))
      })
    },
  ],

  build: { transpile: ['vuetify'] },
  css: ['vuetify/styles', '@mdi/font/css/materialdesignicons.css', '~/assets/css/main.css'],

  vite: {
    vue: { template: { transformAssetUrls } },
  },

  runtimeConfig: {
    // 只在 Nuxt server 端使用（private），不會序列化進 window.__NUXT__ 給瀏覽器。
    // 瀏覽器一律呼叫同源的 /api/**，由 server/api/[...path].ts 轉發到 Spring Boot。
    // 以環境變數 NUXT_API_BASE 覆寫（Docker Compose 內為 http://backend:8080）。
    apiBase: 'http://localhost:8080',
  },

  app: {
    head: {
      title: 'MenuMargin 菜單毛利守門員',
      htmlAttrs: { lang: 'zh-Hant' },
      meta: [
        { name: 'viewport', content: 'width=device-width, initial-scale=1' },
        { name: 'theme-color', content: '#f6f0e4' },
      ],
      // 字型：標題用霞鶩文楷（像手寫菜單板），內文 Noto Sans TC，數字用 IBM Plex Mono。
      // 只是外觀；連不到 Google Fonts 時會退回系統字型，功能不受影響。
      link: [
        { rel: 'preconnect', href: 'https://fonts.googleapis.com' },
        { rel: 'preconnect', href: 'https://fonts.gstatic.com', crossorigin: '' },
        {
          rel: 'stylesheet',
          href: 'https://fonts.googleapis.com/css2?family=IBM+Plex+Mono:wght@400;600&family=LXGW+WenKai+TC:wght@400;700&family=Noto+Sans+TC:wght@400;500;700&display=swap',
        },
      ],
    },
  },
})
