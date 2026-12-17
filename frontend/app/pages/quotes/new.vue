<script setup lang="ts">
// 核心流程：① 貼上報價 → ② 逐筆確認（可修正、可刪除）→ ③ 看哪些菜因此低於目標毛利
const quote = useQuoteStore()
onMounted(() => {
  if (quote.step === 'result') quote.reset() // 從其他頁回來時，重新開始一份新的報價
})

const DEMO_QUOTE = '老闆您好，下週起調整報價：雞胸肉 1公斤 210、雞蛋一箱30顆 195、鮮奶油 1L 300，其他品項不變，謝謝！'

const steps = [
  { key: 'input', label: '貼上報價', hint: '供應商傳來的原文' },
  { key: 'confirm', label: '確認明細', hint: '還不會改到價格' },
  { key: 'result', label: '毛利結果', hint: '哪些菜要調價' },
] as const
const stepIndex = computed(() => steps.findIndex(s => s.key === quote.step))

const belowCount = computed(() => quote.result?.dishes.filter(d => d.belowTarget).length ?? 0)
const alreadyApplied = computed(() => quote.error?.code === 'QUOTE_ALREADY_APPLIED')

// 刪除一筆後，給 6 秒可以「復原」，避免誤刪
const undoOpen = ref(false)
function remove(key: number) {
  quote.removeLine(key)
  undoOpen.value = true
}
function undo() {
  quote.undoRemove()
  undoOpen.value = false
}

// 換步驟時把焦點移到新內容的標題，鍵盤與螢幕閱讀器使用者才知道畫面換了
const stepHeading = ref<HTMLElement | null>(null)
watch(() => quote.step, async () => {
  undoOpen.value = false
  await nextTick()
  stepHeading.value?.focus()
})

// 送出時有欄位錯誤：把游標移到第一個要修正的欄位
async function apply() {
  await quote.apply()
  if (Object.keys(quote.fieldErrors).length) {
    await nextTick()
    document.querySelector<HTMLInputElement>(".v-input--error input")?.focus()
  }
}

function newQuote() {
  quote.reset()
}
</script>

<template>
  <div>
    <BackLink />
    <p class="mm-eyebrow mb-1 mm-rise">調價檢查</p>
    <h1 class="mm-display page-title mm-rise">貼上新報價</h1>

    <!-- 步驟指示：像三張出單的票根 -->
    <ol class="steps" aria-label="步驟">
      <li
        v-for="(s, i) in steps"
        :key="s.key"
        class="step mm-rise"
        :class="{ 'step--active': i === stepIndex, 'step--done': i < stepIndex }"
        :style="{ '--i': i + 1 }"
        :aria-current="i === stepIndex ? 'step' : undefined"
      >
        <span class="step__no mm-num" aria-hidden="true">
          <v-icon v-if="i < stepIndex" icon="mdi-check" size="16" />
          <template v-else>{{ i + 1 }}</template>
        </span>
        <span class="d-flex flex-column min-w-0">
          <span class="step__label"><span class="sr-only">第 {{ i + 1 }} 步：</span>{{ s.label }}</span>
          <span class="step__hint d-none d-sm-inline">{{ s.hint }}</span>
        </span>
      </li>
    </ol>

    <div aria-live="polite">
      <v-alert
        v-if="quote.error"
        type="error"
        variant="tonal"
        class="mb-4"
        :title="alreadyApplied ? '這張報價已經套用過了' : undefined"
        :text="alreadyApplied ? '價格已經更新，不會重複套用。可以回到總覽查看目前毛利。' : quote.error.message"
      >
        <template v-if="alreadyApplied" #append>
          <v-btn variant="outlined" color="error" to="/" @click="quote.reset()">回到總覽</v-btn>
        </template>
      </v-alert>
    </div>

    <!-- ① 貼上報價 -->
    <section v-if="quote.step === 'input'" class="mm-rise" style="--i: 4">
      <h2 ref="stepHeading" tabindex="-1" class="step-title mm-display">供應商說了什麼？</h2>
      <p class="lead">
        把供應商用 LINE 或簡訊傳來的報價直接貼上，系統會整理出每項食材的新價格，確認後才會更新。
      </p>
      <div class="mm-ticket paste">
        <v-textarea
          v-model="quote.text"
          label="供應商報價"
          name="quote-text"
          placeholder="例：雞胸肉 1公斤 185→210、雞蛋一箱30顆 195…"
          rows="6"
          auto-grow
          counter
          autocomplete="off"
          :maxlength="QUOTE_TEXT_MAX"
          :error-messages="quote.fieldErrors.text"
          variant="plain"
          bg-color="transparent"
          class="paste__field"
        />
      </div>
      <div class="actions">
        <v-btn
          color="primary"
          size="large"
          :loading="quote.loading"
          prepend-icon="mdi-text-search"
          @click="quote.parse()"
        >
          解析報價
        </v-btn>
        <v-btn variant="text" :disabled="quote.loading" prepend-icon="mdi-content-paste" @click="quote.text = DEMO_QUOTE">
          填入示範報價
        </v-btn>
      </div>
    </section>

    <!-- ② 確認明細 -->
    <section v-else-if="quote.step === 'confirm'">
      <h2 ref="stepHeading" tabindex="-1" class="step-title mm-display">逐筆對一下</h2>
      <p class="lead">
        以下是{{ quote.suggestion?.parser }}的結果，<strong class="not-yet">還沒有更新任何價格</strong>。請逐筆確認，解析錯誤可以直接修改或刪除。
      </p>

      <v-alert v-if="quote.lines.length === 0" type="info" variant="tonal" class="mb-4">
        沒有找到任何報價。請返回修改原文，例如寫成「食材 規格 價格」。
      </v-alert>

      <div class="d-flex flex-column ga-4 mb-5">
        <QuoteLineEditor
          v-for="(line, i) in quote.lines"
          :key="line.key"
          class="mm-rise"
          :style="{ '--i': i }"
          :line="line"
          :index="i"
          :ingredients="quote.ingredients"
          :errors="quote.fieldErrors"
          @remove="remove(line.key)"
        />
      </div>

      <div class="actions actions--sticky">
        <v-btn
          color="primary"
          size="large"
          :loading="quote.loading"
          :disabled="quote.lines.length === 0 || alreadyApplied"
          prepend-icon="mdi-check"
          @click="apply"
        >
          確認並更新價格
        </v-btn>
        <v-btn variant="text" :disabled="quote.loading" prepend-icon="mdi-arrow-left" @click="quote.backToInput()">
          返回修改原文
        </v-btn>
      </div>

      <v-snackbar v-model="undoOpen" :timeout="6000" location="bottom" color="primary">
        已刪除一筆報價
        <template #actions>
          <v-btn variant="text" color="#ffd8a8" @click="undo">復原</v-btn>
        </template>
      </v-snackbar>
    </section>

    <!-- ③ 毛利結果 -->
    <section v-else-if="quote.result">
      <h2 ref="stepHeading" tabindex="-1" class="step-title mm-display">
        {{ belowCount ? `有 ${belowCount} 道菜要注意` : '這次調價沒有影響目標' }}
      </h2>
      <v-alert
        :type="belowCount ? 'warning' : 'success'"
        variant="tonal"
        class="mb-4"
        :text="belowCount
          ? `價格已更新。有 ${belowCount} 道菜的食材成本率超過 ${pct(quote.result.maxCostRatioPct)}，建議調整售價。`
          : '價格已更新，所有菜色仍在目標毛利內。'"
      />
      <p class="legend">
        <span class="legend__item"><span class="legend__dot" aria-hidden="true" />套用前</span>
        <span class="legend__item"><span class="legend__bar" aria-hidden="true" />套用後</span>
        <span class="legend__item"><span class="legend__limit" aria-hidden="true" />成本率上限</span>
      </p>
      <MarginTable :report="quote.result" show-change />
      <div class="actions mt-5">
        <v-btn color="primary" size="large" to="/" prepend-icon="mdi-view-list">回到總覽</v-btn>
        <v-btn variant="text" prepend-icon="mdi-plus" @click="newQuote">再貼一份報價</v-btn>
      </div>
    </section>
  </div>
</template>

<style scoped>
.page-title {
  font-size: clamp(1.9rem, 5vw, 2.5rem);
  line-height: 1.15;
  margin-bottom: 18px;
}
.min-w-0 {
  min-width: 0;
}

/* ── 步驟票根 ── */
.steps {
  list-style: none;
  padding: 0;
  margin: 0 0 24px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}
.step {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px dashed var(--mm-rule);
  border-radius: 4px;
  color: var(--mm-ink-soft);
  background: rgba(255, 253, 248, 0.5);
}
.step__no {
  flex: none;
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 1.5px solid currentColor;
  font-weight: 600;
}
.step__label {
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.step__hint {
  font-size: 0.75rem;
}
.step--active {
  border-style: solid;
  border-color: var(--mm-ink);
  background: var(--mm-ink);
  color: #fffaf0;
}
.step--done {
  color: var(--mm-herb);
  border-color: var(--mm-herb);
}

.step-title {
  font-size: 1.5rem;
  margin-bottom: 6px;
}
.step-title:focus {
  outline: none;
}
.step-title:focus-visible {
  outline: 2px solid var(--mm-tomato);
}
.lead {
  color: var(--mm-ink-soft);
  margin-bottom: 14px;
  max-width: 62ch;
}
.not-yet {
  color: var(--mm-ink);
  background: linear-gradient(transparent 60%, rgba(168, 106, 0, 0.25) 0);
}

/* ── 貼上區：像一張空白的便條 ── */
.paste {
  padding: 8px 18px 2px;
  background-image: repeating-linear-gradient(transparent 0 31px, rgba(217, 205, 182, 0.55) 31px 32px);
}
.paste__field :deep(textarea) {
  font-family: var(--mm-font-display);
  font-size: 1.1rem;
  line-height: 32px !important;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
}
/* 手機：確認按鈕固定在底部，滑到哪裡都按得到 */
@media (max-width: 599px) {
  .actions--sticky {
    position: sticky;
    bottom: 0;
    z-index: 2;
    margin: 0 -16px;
    padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
    background: rgba(246, 240, 228, 0.95);
    border-top: 3px double var(--mm-rule);
  }
  .actions--sticky .v-btn:first-child {
    flex: 1 1 100%;
  }
  .steps {
    gap: 6px;
  }
  .step {
    padding: 8px;
    gap: 6px;
  }
  .step__label {
    font-size: 0.82rem;
  }
}

/* ── 結果圖例 ── */
.legend {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin: 0 0 10px;
  font-size: 0.8rem;
  color: var(--mm-ink-soft);
}
.legend__item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.legend__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  border: 2px solid var(--mm-ink-soft);
}
.legend__bar {
  width: 18px;
  height: 6px;
  border-radius: 999px;
  background: repeating-linear-gradient(-45deg, var(--mm-tomato) 0 4px, #cf5236 4px 8px);
}
.legend__limit {
  width: 2px;
  height: 14px;
  background: var(--mm-ink);
}
</style>
