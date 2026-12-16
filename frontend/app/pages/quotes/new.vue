<script setup lang="ts">
// 核心流程：① 貼上報價 → ② 逐筆確認（可修正、可刪除）→ ③ 看哪些菜因此低於目標毛利
const quote = useQuoteStore()
onMounted(() => {
  if (quote.step === 'result') quote.reset() // 從其他頁回來時，重新開始一份新的報價
})

const DEMO_QUOTE = '老闆您好，下週起調整報價：雞胸肉 1公斤 210、雞蛋一箱30顆 195、鮮奶油 1L 300，其他品項不變，謝謝！'

const steps = [
  { key: 'input', label: '貼上報價' },
  { key: 'confirm', label: '確認明細' },
  { key: 'result', label: '毛利結果' },
] as const
const stepIndex = computed(() => steps.findIndex(s => s.key === quote.step))

const belowCount = computed(() => quote.result?.dishes.filter(d => d.belowTarget).length ?? 0)
const alreadyApplied = computed(() => quote.error?.code === 'QUOTE_ALREADY_APPLIED')

function newQuote() {
  quote.reset()
}
</script>

<template>
  <div>
    <h1 class="text-h5 mb-4">貼上新報價</h1>

    <!-- 步驟指示 -->
    <div class="d-flex flex-wrap ga-2 mb-6" role="list" aria-label="步驟">
      <v-chip
        v-for="(s, i) in steps"
        :key="s.key"
        role="listitem"
        :color="i === stepIndex ? 'teal-darken-3' : undefined"
        :variant="i === stepIndex ? 'flat' : 'outlined'"
        :aria-current="i === stepIndex ? 'step' : undefined"
      >
        {{ i + 1 }}. {{ s.label }}
      </v-chip>
    </div>

    <v-alert
      v-if="quote.error"
      type="error"
      variant="tonal"
      class="mb-4"
      :title="alreadyApplied ? '這張報價已經套用過了' : undefined"
      :text="alreadyApplied ? '價格已經更新，不會重複套用。可以回到總覽查看目前毛利。' : quote.error.message"
    >
      <template v-if="alreadyApplied" #append>
        <v-btn variant="text" to="/" @click="quote.reset()">回到總覽</v-btn>
      </template>
    </v-alert>

    <!-- ① 貼上報價 -->
    <section v-if="quote.step === 'input'">
      <p class="text-body-2 text-medium-emphasis mb-3">
        把供應商用 LINE 或簡訊傳來的報價直接貼上，系統會整理出每項食材的新價格，確認後才會更新。
      </p>
      <v-textarea
        v-model="quote.text"
        label="供應商報價"
        placeholder="例：雞胸肉 1公斤 185→210、雞蛋一箱30顆 195"
        rows="6"
        auto-grow
        counter
        :maxlength="QUOTE_TEXT_MAX"
        :error-messages="quote.fieldErrors.text"
      />
      <div class="d-flex flex-wrap ga-2">
        <v-btn color="teal-darken-3" :loading="quote.loading" prepend-icon="mdi-text-search" @click="quote.parse()">
          解析報價
        </v-btn>
        <v-btn variant="text" :disabled="quote.loading" @click="quote.text = DEMO_QUOTE">填入示範報價</v-btn>
      </div>
    </section>

    <!-- ② 確認明細 -->
    <section v-else-if="quote.step === 'confirm'">
      <p class="text-body-2 text-medium-emphasis mb-3">
        以下是{{ quote.suggestion?.parser }}的結果，<strong>還沒有更新任何價格</strong>。請逐筆確認，解析錯誤可以直接修改或刪除。
      </p>

      <v-alert v-if="quote.lines.length === 0" type="info" variant="tonal" class="mb-4">
        沒有找到任何報價。請返回修改原文，例如寫成「食材 規格 價格」。
      </v-alert>

      <div class="d-flex flex-column ga-3 mb-4">
        <QuoteLineEditor
          v-for="(line, i) in quote.lines"
          :key="line.key"
          :line="line"
          :index="i"
          :ingredients="quote.ingredients"
          :errors="quote.fieldErrors"
          @remove="quote.removeLine(line.key)"
        />
      </div>

      <div class="d-flex flex-wrap ga-2">
        <v-btn
          color="teal-darken-3"
          :loading="quote.loading"
          :disabled="quote.lines.length === 0 || alreadyApplied"
          prepend-icon="mdi-check"
          @click="quote.apply()"
        >
          確認並更新價格
        </v-btn>
        <v-btn variant="text" :disabled="quote.loading" @click="quote.backToInput()">返回修改原文</v-btn>
      </div>
    </section>

    <!-- ③ 毛利結果 -->
    <section v-else-if="quote.result">
      <v-alert
        :type="belowCount ? 'warning' : 'success'"
        variant="tonal"
        class="mb-4"
        :text="belowCount
          ? `價格已更新。有 ${belowCount} 道菜的食材成本率超過 ${pct(quote.result.maxCostRatioPct)}，建議調整售價。`
          : '價格已更新，所有菜色仍在目標毛利內。'"
      />
      <MarginTable :report="quote.result" show-change />
      <div class="d-flex flex-wrap ga-2 mt-4">
        <v-btn color="teal-darken-3" to="/">回到總覽</v-btn>
        <v-btn variant="text" @click="newQuote">再貼一份報價</v-btn>
      </div>
    </section>
  </div>
</template>
