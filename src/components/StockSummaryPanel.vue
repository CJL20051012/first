<template>
  <aside class="summary-panel card">
    <div class="stock-heading">
      <h2>{{ stock?.name || '加载中' }}</h2>
      <p>{{ stockCode }}</p>
    </div>

    <div class="summary-section">
      <h3>公司概况</h3>
      <div class="summary-row"><span>行业</span><strong>{{ stock?.industry || '--' }}</strong></div>
      <div class="summary-row"><span>上市日期</span><strong>{{ stock?.listingDate || '--' }}</strong></div>
      <div class="summary-row"><span>总市值</span><strong>{{ stock?.marketCap || '--' }}</strong></div>
    </div>

    <div class="summary-section">
      <h3>关键指标</h3>
      <div class="summary-row"><span>毛利率</span><strong>{{ grossMargin }}</strong></div>
      <div class="summary-row"><span>净利润</span><strong>{{ netProfit }}</strong></div>
      <div class="summary-row"><span>ROE</span><strong>{{ roe }}</strong></div>
    </div>

    <div class="summary-section">
      <h3>年份切换</h3>
      <div class="year-list">
        <button
          v-for="year in years"
          :key="year"
          class="year-item"
          :class="{ active: selectedYear === year }"
          type="button"
          @click="$emit('select-year', year)"
        >
          {{ year }}
        </button>
      </div>
    </div>
  </aside>
</template>

<script setup>
defineProps({
  stock: { type: Object, default: null },
  stockCode: { type: String, default: '' },
  years: { type: Array, default: () => [] },
  selectedYear: { type: Number, required: true },
  grossMargin: { type: String, default: '--' },
  netProfit: { type: String, default: '--' },
  roe: { type: String, default: '--' }
})

defineEmits(['select-year'])
</script>

<style scoped>
.summary-panel {
  width: 280px;
  flex-shrink: 0;
}

.stock-heading {
  margin-bottom: 20px;
}

.stock-heading h2 {
  font-size: 22px;
  margin-bottom: 4px;
}

.stock-heading p {
  color: var(--color-text-secondary);
}

.summary-section + .summary-section {
  margin-top: 24px;
}

.summary-section h3 {
  margin-bottom: 12px;
  font-size: 16px;
}

.summary-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px solid var(--color-border-light);
}

.year-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.year-item {
  padding: 8px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
}

.year-item.active {
  background: var(--color-primary);
  color: #fff;
  border-color: var(--color-primary);
}

@media (max-width: 768px) {
  .summary-panel {
    width: 100%;
  }
}
</style>
