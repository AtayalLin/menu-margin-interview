<script setup lang="ts">
// 回到上一層（毛利總覽）。用固定的連結而不是瀏覽器的「上一頁」：
// 直接開啟網址進來的使用者按瀏覽器上一頁會離開系統，固定連結永遠回到總覽。
withDefaults(defineProps<{ to?: string, label?: string }>(), { to: '/', label: '回到毛利總覽' })
</script>

<template>
  <v-btn :to="to" variant="text" prepend-icon="mdi-arrow-left" class="back-link" density="comfortable">
    {{ label }}
  </v-btn>
</template>

<style scoped>
.back-link {
  margin: 0 0 8px -12px;
  color: var(--mm-ink-soft);
}
</style>
