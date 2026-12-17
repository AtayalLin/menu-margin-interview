<script setup lang="ts">
const auth = useAuthStore()

async function logout() {
  await auth.logout()
  await navigateTo('/login')
}
</script>

<template>
  <a href="#main" class="mm-skip">跳到主要內容</a>

  <v-app-bar color="transparent" flat height="68" class="mm-bar">
    <v-container class="d-flex align-center py-0" style="max-width: 1040px">
      <NuxtLink to="/" class="mm-brand" aria-label="菜單毛利守門員，回到毛利總覽">
        <span class="mm-brand__mark" aria-hidden="true">毛</span>
        <span class="d-flex flex-column">
          <span class="mm-display mm-brand__name">菜單毛利守門員</span>
          <span class="mm-eyebrow" translate="no">MenuMargin</span>
        </span>
      </NuxtLink>
      <v-spacer />
      <template v-if="auth.user">
        <span class="mm-store" :title="auth.user.storeName">
          <v-icon icon="mdi-storefront-outline" size="18" aria-hidden="true" />
          <span class="mm-store__name">{{ auth.user.storeName }}</span>
        </span>
        <!-- 手機只顯示圖示，讓出空間給店名 -->
        <v-btn class="d-none d-sm-flex" variant="text" prepend-icon="mdi-logout" @click="logout">登出</v-btn>
        <v-btn class="d-sm-none" variant="text" icon="mdi-logout" aria-label="登出" @click="logout" />
      </template>
    </v-container>
  </v-app-bar>

  <v-main id="main" tabindex="-1">
    <v-container class="pt-4 pb-12" style="max-width: 1040px">
      <slot />
    </v-container>
  </v-main>
</template>

<style scoped>
.mm-bar {
  background: rgba(246, 240, 228, 0.88) !important;
  backdrop-filter: blur(6px);
  border-bottom: 3px double var(--mm-rule);
}
.mm-brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  color: var(--mm-ink);
  text-decoration: none;
}
.mm-brand__mark {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--mm-tomato);
  color: #fff8ee;
  font-family: var(--mm-font-display);
  font-size: 1.2rem;
  font-weight: 700;
  box-shadow: inset 0 0 0 3px rgba(255, 248, 238, 0.35);
  transform: rotate(-8deg);
}
.mm-brand__name {
  font-size: 1.25rem;
  line-height: 1.1;
  white-space: nowrap;
}
.mm-brand {
  flex: none;
}
.mm-store {
  display: inline-flex;
  min-width: 0;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  margin-right: 8px;
  border: 1px dashed var(--mm-rule);
  border-radius: 999px;
  font-size: 0.875rem;
  color: var(--mm-ink-soft);
  max-width: 240px;
}
.mm-store__name {
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
@media (max-width: 599px) {
  .mm-store {
    max-width: 132px;
    margin-right: 0;
    padding: 3px 8px;
    font-size: 0.78rem;
  }
  .mm-brand .mm-eyebrow {
    display: none;
  }
  .mm-brand {
    gap: 8px;
  }
  .mm-brand__mark {
    width: 32px;
    height: 32px;
    font-size: 1rem;
  }
  .mm-brand__name {
    font-size: 1.05rem;
  }
  .mm-store {
    flex: 0 1 auto;
    margin-left: 8px;
  }
}
#main:focus {
  outline: none;
}
</style>
