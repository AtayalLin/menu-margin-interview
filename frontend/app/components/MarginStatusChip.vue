<script setup lang="ts">
defineProps<{ below: boolean }>()
</script>

<template>
  <v-chip v-if="below" color="red" size="small" prepend-icon="mdi-alert">低於目標</v-chip>
  <v-chip v-else color="green" size="small" variant="tonal" prepend-icon="mdi-check">正常</v-chip>
</template>
