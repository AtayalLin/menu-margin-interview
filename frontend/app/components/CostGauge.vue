<script setup lang="ts">
// 成本率量尺：一眼看出這道菜離「成本率上限」還有多遠，套用報價後也看得到往哪裡移動。
// 只是視覺輔助，數字仍以旁邊的文字為準；螢幕閱讀器讀 aria-label。
const props = defineProps<{
  value: number // 目前成本率（%）
  limit: number // 成本率上限（%）
  previous?: number | null // 套用報價前的成本率（%）
}>()

const SCALE_MAX = 60 // 量尺顯示 0～60%，超過時貼齊右端
const pos = (n: number) => `${Math.min(Math.max(n, 0), SCALE_MAX) / SCALE_MAX * 100}%`
const over = computed(() => props.value > props.limit)
const moved = computed(() => props.previous != null && Math.abs(props.previous - props.value) >= 0.05)

const label = computed(() => {
  const base = `成本率 ${pct(props.value)}，上限 ${pct(props.limit)}`
  return moved.value ? `${base}，套用前 ${pct(props.previous)}` : base
})
</script>

<template>
  <div class="gauge" :class="{ 'gauge--over': over }" role="img" :aria-label="label">
    <div class="gauge__track">
      <div class="gauge__fill" :style="{ width: pos(value) }" />
      <div v-if="moved" class="gauge__prev" :style="{ left: pos(previous!) }" />
      <div class="gauge__limit" :style="{ left: pos(limit) }" />
    </div>
  </div>
</template>

<style scoped>
.gauge {
  width: 100%;
  min-width: 96px;
  padding: 3px 0;
}
.gauge__track {
  position: relative;
  height: 8px;
  border-radius: 999px;
  background: repeating-linear-gradient(90deg, var(--mm-paper-deep) 0 calc(100% / 12 - 1px), var(--mm-rule) 0 calc(100% / 12));
}
.gauge__fill {
  position: absolute;
  inset: 0 auto 0 0;
  border-radius: 999px;
  background: var(--mm-herb);
  transform-origin: left center;
  animation: gauge-grow 0.7s cubic-bezier(0.2, 0.7, 0.2, 1) both;
}
.gauge--over .gauge__fill {
  background: repeating-linear-gradient(-45deg, var(--mm-tomato) 0 6px, #cf5236 6px 12px);
}
.gauge__limit {
  position: absolute;
  top: -5px;
  bottom: -5px;
  width: 2px;
  margin-left: -1px;
  background: var(--mm-ink);
}
.gauge__prev {
  position: absolute;
  top: 50%;
  width: 8px;
  height: 8px;
  margin: -4px 0 0 -4px;
  border-radius: 50%;
  background: var(--mm-card);
  border: 2px solid var(--mm-ink-soft);
}
@keyframes gauge-grow {
  from {
    transform: scaleX(0);
  }
}
@media (prefers-reduced-motion: reduce) {
  .gauge__fill {
    animation: none;
  }
}
</style>
