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
</script>

<template>
  <v-card variant="outlined" class="pa-4">
    <div class="d-flex justify-space-between align-start mb-2">
      <div class="text-body-2">
        <span class="text-medium-emphasis">原文：</span>{{ line.source.sourceText }}
      </div>
      <v-btn
        icon="mdi-close"
        size="small"
        variant="text"
        :aria-label="`刪除第 ${index + 1} 筆`"
        @click="$emit('remove')"
      />
    </div>

    <v-alert
      v-for="w in line.source.warnings"
      :key="w"
      type="warning"
      variant="tonal"
      density="compact"
      class="mb-2"
      :text="w"
    />

    <v-row dense>
      <v-col cols="12" md="5">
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
          label="進貨數量"
          :suffix="unitLabel(selected?.baseUnit)"
          :error-messages="err('purchaseQty')"
        />
      </v-col>
      <v-col cols="6" md="4">
        <v-text-field
          v-model.number="line.purchasePrice"
          type="number"
          label="新價格"
          prefix="$"
          :error-messages="err('purchasePrice')"
        />
      </v-col>
    </v-row>
  </v-card>
</template>
