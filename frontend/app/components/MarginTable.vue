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
    <div v-if="smAndDown" class="d-flex flex-column ga-3">
      <v-card
        v-for="d in dishes"
        :key="d.id"
        :color="d.belowTarget ? 'red-lighten-5' : undefined"
        variant="flat"
        border
      >
        <v-card-item>
          <div class="d-flex justify-space-between align-center">
            <span class="text-subtitle-1 font-weight-medium">{{ d.name }}</span>
            <MarginStatusChip :below="d.belowTarget" />
          </div>
          <div class="text-body-2 mt-2">
            售價 {{ money(d.price) }} ・ 成本 {{ money(d.cost, 2) }}
          </div>
          <div class="text-body-2">
            成本率
            <template v-if="showChange && d.previousCostRatioPct != null">{{ pct(d.previousCostRatioPct) }} → </template>
            <strong>{{ pct(d.costRatioPct) }}</strong>
          </div>
          <div v-if="d.suggestedPrice != null" class="text-body-2 text-red-darken-2 mt-1">
            建議售價調整為 <strong>{{ money(d.suggestedPrice) }}</strong>
          </div>
        </v-card-item>
      </v-card>
    </div>

    <v-table v-else density="comfortable">
      <thead>
        <tr>
          <th>菜色</th>
          <th class="text-right">售價</th>
          <th class="text-right">食材成本</th>
          <th class="text-right">成本率</th>
          <th>狀態</th>
          <th class="text-right">建議售價</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="d in dishes" :key="d.id" :class="{ 'bg-red-lighten-5': d.belowTarget }">
          <td>{{ d.name }}</td>
          <td class="text-right">{{ money(d.price) }}</td>
          <td class="text-right">{{ money(d.cost, 2) }}</td>
          <td class="text-right">
            <span v-if="showChange && d.previousCostRatioPct != null" class="text-medium-emphasis">
              {{ pct(d.previousCostRatioPct) }} →
            </span>
            <strong>{{ pct(d.costRatioPct) }}</strong>
          </td>
          <td><MarginStatusChip :below="d.belowTarget" /></td>
          <td class="text-right">
            <strong v-if="d.suggestedPrice != null" class="text-red-darken-2">{{ money(d.suggestedPrice) }}</strong>
            <span v-else class="text-medium-emphasis">—</span>
          </td>
        </tr>
      </tbody>
    </v-table>
  </div>
</template>
