<script setup lang="ts">
import type { MarginReport } from '~~/shared/types/api'

// 毛利總覽：目前每道菜的成本率與是否低於目標
const report = ref<MarginReport | null>(null)
const loading = ref(true)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    report.value = await apiFetch<MarginReport>('/api/dishes/margins')
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : '載入失敗'
  } finally {
    loading.value = false
  }
}
onMounted(load)

const belowCount = computed(() => report.value?.dishes.filter(d => d.belowTarget).length ?? 0)
</script>

<template>
  <div>
    <div class="d-flex flex-wrap justify-space-between align-center ga-3 mb-4">
      <div>
        <h1 class="text-h5">毛利總覽</h1>
        <p v-if="report" class="text-body-2 text-medium-emphasis">
          目標毛利 {{ pct(report.targetMarginPct) }}，也就是食材成本率不超過 {{ pct(report.maxCostRatioPct) }}
        </p>
      </div>
      <v-btn color="teal-darken-3" prepend-icon="mdi-clipboard-text" to="/quotes/new">貼上新報價</v-btn>
    </div>

    <v-skeleton-loader v-if="loading" type="table" />

    <v-alert v-else-if="error" type="error" variant="tonal" :text="error">
      <template #append>
        <v-btn variant="text" @click="load">重試</v-btn>
      </template>
    </v-alert>

    <template v-else-if="report">
      <v-alert
        :type="belowCount ? 'warning' : 'success'"
        variant="tonal"
        class="mb-4"
        :text="belowCount ? `有 ${belowCount} 道菜低於目標毛利，建議調整售價` : '所有菜色都在目標毛利內'"
      />
      <MarginTable :report="report" />
    </template>
  </div>
</template>
