<script setup lang="ts">
import { useDisplay } from 'vuetify'
import type { MarginReport } from '~~/shared/types/api'

// 毛利結果。桌機用表格方便比較；手機改成卡片，避免橫向捲動。
// 菜名等文字一律用 {{ }} 純文字輸出（不使用 v-html），內容含 HTML 也只會顯示成文字。
const props = defineProps<{
  report: MarginReport
  showChange?: boolean // 套用報價後顯示「套用前 → 套用後」
}>()

const { smAndDown } = useDisplay()

const dishes = computed(() =>
  // 低於目標的排前面，老闆第一眼就看到要處理的菜
  [...props.report.dishes].sort((a, b) => Number(b.belowTarget) - Number(a.belowTarget)),
)
</script>

<template>
  <div>
    <ul v-if="smAndDown" class="cards" aria-label="各菜色毛利">
      <li
        v-for="(d, i) in dishes"
        :key="d.id"
        class="mm-ticket card mm-rise"
        :class="{ 'card--below': d.belowTarget }"
        :style="{ '--i': i }"
      >
        <div class="d-flex justify-space-between align-start ga-3">
          <span class="card__name">{{ d.name }}</span>
          <MarginStatusChip :below="d.belowTarget" />
        </div>
        <dl class="card__facts">
          <div><dt>售價</dt><dd class="mm-num">{{ money(d.price) }}</dd></div>
          <div><dt>成本</dt><dd class="mm-num">{{ money(d.cost, 2) }}</dd></div>
          <div>
            <dt>成本率</dt>
            <dd class="mm-num">
              <span v-if="showChange && d.previousCostRatioPct != null" class="text-medium-emphasis">{{ pct(d.previousCostRatioPct) }} → </span>
              <strong>{{ pct(d.costRatioPct) }}</strong>
            </dd>
          </div>
        </dl>
        <CostGauge
          :value="d.costRatioPct"
          :limit="report.maxCostRatioPct"
          :previous="showChange ? d.previousCostRatioPct : null"
        />
        <p v-if="d.suggestedPrice != null" class="card__suggest">
          建議售價調整為 <strong class="mm-num">{{ money(d.suggestedPrice) }}</strong>
        </p>
      </li>
    </ul>

    <div v-else class="mm-ticket ledger-wrap">
      <table class="ledger">
        <caption class="sr-only">各菜色的售價、食材成本、成本率與建議售價</caption>
        <thead>
          <tr>
            <th scope="col">菜色</th>
            <th scope="col" class="num">售價</th>
            <th scope="col" class="num">食材成本</th>
            <th scope="col" class="num">成本率</th>
            <th scope="col" class="gauge-col">
              <span class="sr-only">成本率量尺</span>
              <span aria-hidden="true">上限 {{ pct(report.maxCostRatioPct) }} ┃</span>
            </th>
            <th scope="col">狀態</th>
            <th scope="col" class="num">建議售價</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="(d, i) in dishes"
            :key="d.id"
            class="mm-rise"
            :class="{ 'row--below': d.belowTarget }"
            :style="{ '--i': i }"
          >
            <th scope="row" class="dish">{{ d.name }}</th>
            <td class="num mm-num">{{ money(d.price) }}</td>
            <td class="num mm-num">{{ money(d.cost, 2) }}</td>
            <td class="num mm-num">
              <span v-if="showChange && d.previousCostRatioPct != null" class="text-medium-emphasis">
                {{ pct(d.previousCostRatioPct) }} →
              </span>
              <strong>{{ pct(d.costRatioPct) }}</strong>
            </td>
            <td class="gauge-col">
              <CostGauge
                :value="d.costRatioPct"
                :limit="report.maxCostRatioPct"
                :previous="showChange ? d.previousCostRatioPct : null"
              />
            </td>
            <td><MarginStatusChip :below="d.belowTarget" /></td>
            <td class="num mm-num">
              <strong v-if="d.suggestedPrice != null" class="suggest">{{ money(d.suggestedPrice) }}</strong>
              <span v-else class="text-medium-emphasis">—</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
/* ── 桌機：帳本表格 ── */
.ledger-wrap {
  overflow-x: auto;
}
.ledger {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.95rem;
}
.ledger th,
.ledger td {
  padding: 12px 14px;
  text-align: left;
  vertical-align: middle;
  border-bottom: 1px dashed var(--mm-rule);
}
.ledger thead th {
  font-family: var(--mm-font-num);
  font-size: 0.72rem;
  font-weight: 600;
  letter-spacing: 0.12em;
  color: var(--mm-ink-soft);
  border-bottom: 3px double var(--mm-rule);
  white-space: nowrap;
}
.ledger tbody tr:last-child > * {
  border-bottom: 0;
}
.ledger .num {
  text-align: right;
  white-space: nowrap;
}
.ledger .dish {
  font-weight: 700;
  min-width: 0;
  overflow-wrap: anywhere;
}
.ledger .gauge-col {
  width: 22%;
  text-align: right;
}
.row--below {
  background: linear-gradient(90deg, var(--mm-tomato-wash), transparent 85%);
}
.row--below .dish {
  box-shadow: inset 4px 0 0 var(--mm-tomato);
}
.suggest {
  color: var(--mm-tomato);
  font-size: 1.05rem;
}

/* ── 手機：出單卡片 ── */
.cards {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 12px;
}
.card {
  padding: 14px 16px;
}
.card--below {
  border-left: 4px solid var(--mm-tomato);
}
.card__name {
  font-weight: 700;
  font-size: 1.05rem;
  min-width: 0;
  overflow-wrap: anywhere;
}
.card__facts {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin: 10px 0 8px;
}
.card__facts dt {
  font-size: 0.72rem;
  color: var(--mm-ink-soft);
}
.card__facts dd {
  margin: 0;
  font-size: 0.9rem;
}
.card__suggest {
  margin: 8px 0 0;
  padding-top: 8px;
  border-top: 1px dashed var(--mm-rule);
  color: var(--mm-tomato);
  font-size: 0.9rem;
}
</style>
