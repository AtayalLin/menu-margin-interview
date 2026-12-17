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
    error.value = e instanceof ApiError ? e.message : '載入失敗，請按「重試」'
  } finally {
    loading.value = false
  }
}
onMounted(load)

const belowCount = computed(() => report.value?.dishes.filter(d => d.belowTarget).length ?? 0)
</script>

<template>
  <div>
    <header class="hero mm-rise">
      <div class="min-w-0">
        <p class="mm-eyebrow mb-1">今日帳面</p>
        <h1 class="mm-display hero__title">毛利總覽</h1>
        <p v-if="report" class="hero__sub">
          目標毛利 <span class="mm-num">{{ pct(report.targetMarginPct) }}</span>，也就是食材成本率不超過
          <span class="mm-num">{{ pct(report.maxCostRatioPct) }}</span>
        </p>
      </div>
      <div class="hero__actions">
        <v-btn variant="outlined" size="large" prepend-icon="mdi-basket-outline" to="/ingredients">我的食材</v-btn>
        <v-btn color="error" size="large" prepend-icon="mdi-clipboard-text-outline" to="/quotes/new" class="hero__cta">
          貼上新報價
        </v-btn>
      </div>
    </header>

    <div v-if="loading" aria-live="polite">
      <span class="sr-only">載入中…</span>
      <v-skeleton-loader type="heading, table-tbody" class="mm-ticket" />
    </div>

    <v-alert v-else-if="error" type="error" variant="tonal" :text="error" role="alert">
      <template #append>
        <v-btn variant="outlined" color="error" prepend-icon="mdi-refresh" @click="load">重試</v-btn>
      </template>
    </v-alert>

    <template v-else-if="report">
      <section class="stubs" aria-label="摘要">
        <div class="stub mm-ticket mm-rise" style="--i: 1">
          <span class="stub__label">菜色</span>
          <span class="stub__value mm-num">{{ report.dishes.length }}</span>
          <span class="stub__unit">道</span>
        </div>
        <div class="stub mm-ticket mm-rise" :class="{ 'stub--alert': belowCount }" style="--i: 2">
          <span class="stub__label">低於目標</span>
          <span class="stub__value mm-num">{{ belowCount }}</span>
          <span class="stub__unit">道</span>
        </div>
        <div class="stub mm-ticket mm-rise" style="--i: 3">
          <span class="stub__label">成本率上限</span>
          <span class="stub__value mm-num">{{ pct(report.maxCostRatioPct) }}</span>
        </div>
      </section>

      <v-alert
        :type="belowCount ? 'warning' : 'success'"
        variant="tonal"
        class="mb-4 mm-rise"
        style="--i: 4"
        aria-live="polite"
        :text="belowCount ? `有 ${belowCount} 道菜低於目標毛利，建議調整售價` : '所有菜色都在目標毛利內'"
      />
      <MarginTable :report="report" />
    </template>
  </div>
</template>

<style scoped>
.hero {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}
.hero__title {
  font-size: clamp(2rem, 5vw, 2.75rem);
  line-height: 1.1;
}
.hero__sub {
  margin: 6px 0 0;
  color: var(--mm-ink-soft);
}
.min-w-0 {
  min-width: 0;
}
.hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.stubs {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}
.stub {
  display: grid;
  grid-template-columns: auto 1fr;
  align-items: baseline;
  column-gap: 6px;
  padding: 12px 16px;
  border-left: 4px solid var(--mm-herb);
}
.stub--alert {
  border-left-color: var(--mm-tomato);
}
.stub--alert .stub__value {
  color: var(--mm-tomato);
}
.stub__label {
  grid-column: 1 / -1;
  font-size: 0.78rem;
  color: var(--mm-ink-soft);
}
.stub__value {
  font-size: clamp(1.5rem, 4vw, 2rem);
  font-weight: 600;
  line-height: 1.2;
}
.stub__unit {
  color: var(--mm-ink-soft);
  font-size: 0.85rem;
}
@media (max-width: 599px) {
  .hero__actions {
    width: 100%;
  }
  .hero__actions .v-btn {
    flex: 1 1 0;
  }
  .stub {
    padding: 10px 12px;
  }
}
</style>
