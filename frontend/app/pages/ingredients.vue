<script setup lang="ts">
import { useDisplay } from 'vuetify'
import type { Ingredient } from '~~/shared/types/api'

// 我的食材（唯讀）：讓店家核對代為建檔的資料、看目前的價格與最後更新時間。
// 刻意不提供新增／修改／刪除（PROPOSAL Q3）：價格一律透過「貼上新報價 → 確認」更新，毛利才會跟著重算。
const items = ref<Ingredient[]>([])
const loading = ref(true)
const error = ref('')
const { smAndDown } = useDisplay()

async function load() {
  loading.value = true
  error.value = ''
  try {
    items.value = await apiFetch<Ingredient[]>('/api/ingredients')
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : '載入失敗，請按「重試」'
  } finally {
    loading.value = false
  }
}
onMounted(load)

const WEEK = 7 * 24 * 60 * 60 * 1000
const isRecent = (iso: string) => Date.now() - new Date(iso).getTime() < WEEK
const recentCount = computed(() => items.value.filter(i => isRecent(i.updatedAt)).length)
</script>

<template>
  <div>
    <BackLink />
    <header class="head mm-rise">
      <div class="min-w-0">
        <p class="mm-eyebrow mb-1">店內資料</p>
        <h1 class="mm-display head__title">我的食材</h1>
        <p class="head__sub">
          目前的進貨規格與價格。食材由我們協助建檔；價格請用「貼上新報價」更新，確認後每道菜的毛利會自動重算。
        </p>
      </div>
      <v-btn color="error" size="large" prepend-icon="mdi-clipboard-text-outline" to="/quotes/new">貼上新報價</v-btn>
    </header>

    <div v-if="loading" aria-live="polite">
      <span class="sr-only">載入中…</span>
      <v-skeleton-loader type="table-tbody" class="mm-ticket" />
    </div>

    <v-alert v-else-if="error" type="error" variant="tonal" :text="error" role="alert">
      <template #append>
        <v-btn variant="outlined" color="error" prepend-icon="mdi-refresh" @click="load">重試</v-btn>
      </template>
    </v-alert>

    <v-alert v-else-if="items.length === 0" type="info" variant="tonal">
      還沒有建立任何食材。請聯絡我們協助建檔。
    </v-alert>

    <template v-else>
      <p class="summary mm-rise" style="--i: 1">
        共 <span class="mm-num">{{ items.length }}</span> 項食材<template v-if="recentCount">，其中 <span class="mm-num">{{ recentCount }}</span> 項在最近 7 天更新過價格</template>
      </p>

      <ul v-if="smAndDown" class="cards" aria-label="食材清單">
        <li v-for="(i, n) in items" :key="i.id" class="mm-ticket card mm-rise" :style="{ '--i': n + 2 }">
          <div class="d-flex justify-space-between align-start ga-3">
            <span class="card__name">{{ i.name }}</span>
            <span v-if="isRecent(i.updatedAt)" class="fresh">最近更新</span>
          </div>
          <div class="card__row">
            <span class="mm-num">{{ packSize(i.purchaseQty, i.baseUnit) }}</span>
            <strong class="mm-num">{{ money(i.purchasePrice) }}</strong>
          </div>
          <div class="card__time">最後更新 {{ dateTime(i.updatedAt) }}</div>
        </li>
      </ul>

      <div v-else class="mm-ticket table-wrap mm-rise" style="--i: 2">
        <table class="ledger">
          <caption class="sr-only">食材的進貨規格、價格與最後更新時間</caption>
          <thead>
            <tr>
              <th scope="col">食材</th>
              <th scope="col" class="num">進貨規格</th>
              <th scope="col" class="num">價格</th>
              <th scope="col">最後更新</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="i in items" :key="i.id">
              <th scope="row" class="name">{{ i.name }}</th>
              <td class="num mm-num">{{ packSize(i.purchaseQty, i.baseUnit) }}</td>
              <td class="num mm-num"><strong>{{ money(i.purchasePrice) }}</strong></td>
              <td>
                <span class="mm-num time">{{ dateTime(i.updatedAt) }}</span>
                <span v-if="isRecent(i.updatedAt)" class="fresh ml-2">最近更新</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
  </div>
</template>

<style scoped>
.head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}
.head__title {
  font-size: clamp(2rem, 5vw, 2.75rem);
  line-height: 1.1;
}
.head__sub {
  margin: 6px 0 0;
  max-width: 60ch;
  color: var(--mm-ink-soft);
}
.min-w-0 {
  min-width: 0;
}
.summary {
  margin: 0 0 10px;
  color: var(--mm-ink-soft);
}
.fresh {
  display: inline-block;
  padding: 1px 8px;
  border: 1.5px dashed var(--mm-mustard);
  border-radius: 4px;
  color: var(--mm-mustard);
  font-size: 0.75rem;
  font-weight: 700;
  white-space: nowrap;
}

.table-wrap {
  overflow-x: auto;
}
.ledger {
  width: 100%;
  border-collapse: collapse;
}
.ledger th,
.ledger td {
  padding: 12px 14px;
  text-align: left;
  border-bottom: 1px dashed var(--mm-rule);
}
.ledger thead th {
  font-family: var(--mm-font-num);
  font-size: 0.72rem;
  font-weight: 600;
  letter-spacing: 0.12em;
  color: var(--mm-ink-soft);
  border-bottom: 3px double var(--mm-rule);
}
.ledger tbody tr:last-child > * {
  border-bottom: 0;
}
.ledger .num {
  text-align: right;
  white-space: nowrap;
}
.ledger .name {
  font-weight: 700;
  overflow-wrap: anywhere;
}
.time {
  color: var(--mm-ink-soft);
  font-size: 0.85rem;
}

.cards {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 10px;
}
.card {
  padding: 12px 16px;
}
.card__name {
  font-weight: 700;
  min-width: 0;
  overflow-wrap: anywhere;
}
.card__row {
  display: flex;
  justify-content: space-between;
  margin-top: 6px;
}
.card__time {
  margin-top: 4px;
  font-size: 0.78rem;
  color: var(--mm-ink-soft);
}
@media (max-width: 599px) {
  .head .v-btn {
    width: 100%;
  }
}
</style>
