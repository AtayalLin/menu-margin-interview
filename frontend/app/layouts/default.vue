<script setup lang="ts">
const auth = useAuthStore()

async function logout() {
  await auth.logout()
  await navigateTo('/login')
}
</script>

<template>
  <v-app-bar color="teal-darken-3" density="comfortable" flat>
    <v-app-bar-title>
      <NuxtLink to="/" class="text-white text-decoration-none">菜單毛利守門員</NuxtLink>
    </v-app-bar-title>
    <template v-if="auth.user" #append>
      <span class="text-body-2 mr-2 d-none d-sm-inline">{{ auth.user.storeName }}</span>
      <v-btn variant="text" prepend-icon="mdi-logout" @click="logout">登出</v-btn>
    </template>
  </v-app-bar>
  <v-main>
    <v-container class="py-6" style="max-width: 1000px">
      <slot />
    </v-container>
  </v-main>
</template>
