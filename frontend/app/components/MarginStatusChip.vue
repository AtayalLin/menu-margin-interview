<script setup lang="ts">
defineProps<{ below: boolean }>()
</script>

<template>
  <span class="stamp" :class="below ? 'stamp--below' : 'stamp--ok'">
    <v-icon :icon="below ? 'mdi-alert' : 'mdi-check'" size="14" aria-hidden="true" />
    {{ below ? '低於目標' : '正常' }}
  </span>
</template>

<style scoped>
/* 像蓋在單子上的印章：框線 + 微微傾斜（只有「低於目標」） */
.stamp {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  border: 1.5px solid currentColor;
  border-radius: 4px;
  font-size: 0.8rem;
  font-weight: 700;
  white-space: nowrap;
  line-height: 1.5;
}
.stamp--below {
  color: var(--mm-tomato);
  background: var(--mm-tomato-wash);
  transform: rotate(-2deg);
}
.stamp--ok {
  color: var(--mm-herb);
  border-style: dashed;
}
</style>
