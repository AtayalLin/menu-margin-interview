<script setup lang="ts">
import type { Ingredient } from '~~/shared/types/api'
import type { ConfirmLine } from '~/stores/quote'

// 確認畫面的一筆報價：顯示原文與警示，讓使用者修正解析錯誤的食材、數量或價格，或整筆刪除。
// line 是 Pinia store 裡的物件，欄位直接以 v-model 修改 store 狀態（不重新指定 prop 本身）。
const props = defineProps<{
  line: ConfirmLine
  index: number
  ingredients: Ingredient[]
  errors: Record<string, string>
}>()
defineEmits<{ remove: [] }>()

const selected = computed(() => props.ingredients.find(i => i.id === props.line.ingredientId))
const err = (field: string) => props.errors[`lines[${props.index}].${field}`]
const change = computed(() => props.line.source.unitCostChangePct)
</script>

<template>
  <article class="mm-ticket mm-ticket--torn line" :aria-label="`第 ${index + 1} 筆報價`">
    <header class="line__head">
      <span class="line__no mm-num" aria-hidden="true">#{{ String(index + 1).padStart(2, '0') }}</span>
      <blockquote class="line__source">
        <span class="sr-only">原文：</span>{{ line.source.sourceText }}
      </blockquote>
      <v-btn
        icon="mdi-close"
        size="small"
        variant="text"
        :aria-label="`刪除第 ${index + 1} 筆`"
        @click="$emit('remove')"
      />
    </header>

    <div v-if="change != null && !line.source.warnings.length" class="line__change mm-num">
      單位成本 {{ change > 0 ? '+' : '' }}{{ change }}%
    </div>

    <v-alert
      v-for="w in line.source.warnings"
      :key="w"
      type="warning"
      variant="tonal"
      density="compact"
      class="mb-3"
      :text="w"
    />

    <v-row dense>
      <v-col cols="12" md="5" class="mb-2 mb-md-0">
        <v-select
          v-model="line.ingredientId"
          :items="ingredients"
          item-title="name"
          item-value="id"
          label="食材"
          :error-messages="err('ingredientId')"
          :hint="selected ? `目前：${selected.purchaseQty} ${unitLabel(selected.baseUnit)} / ${money(selected.purchasePrice)}` : ''"
          persistent-hint
        />
      </v-col>
      <v-col cols="6" md="3">
        <v-text-field
          v-model.number="line.purchaseQty"
          type="number"
          inputmode="decimal"
          label="進貨數量"
          autocomplete="off"
          :suffix="unitLabel(selected?.baseUnit)"
          :error-messages="err('purchaseQty')"
          class="mm-num"
        />
      </v-col>
      <v-col cols="6" md="4">
        <v-text-field
          v-model.number="line.purchasePrice"
          type="number"
          inputmode="decimal"
          label="新價格"
          autocomplete="off"
          prefix="$"
          :error-messages="err('purchasePrice')"
          class="mm-num"
        />
      </v-col>
    </v-row>
  </article>
</template>

<style scoped>
.line {
  padding: 16px 16px 6px;
  margin-top: 8px;
}
.line__head {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: start;
  gap: 10px;
  margin-bottom: 10px;
}
.line__no {
  padding-top: 4px;
  font-size: 0.8rem;
  color: var(--mm-ink-soft);
}
.line__source {
  margin: 0;
  padding: 4px 0 4px 12px;
  border-left: 3px solid var(--mm-rule);
  font-family: var(--mm-font-display);
  font-size: 1.05rem;
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.line__change {
  display: inline-block;
  margin: 0 0 10px;
  padding: 1px 8px;
  border-radius: 4px;
  background: var(--mm-paper);
  font-size: 0.8rem;
  color: var(--mm-ink-soft);
}
</style>
