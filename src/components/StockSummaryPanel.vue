<template>
  <aside class="summary-panel card">
    <div class="stock-heading">
      <span class="pill-badge">单股总览</span>
      <h2>{{ stock?.name || '加载中' }}</h2>
      <p>{{ stockCode }}</p>
    </div>

    <div class="highlight-grid">
      <article class="highlight-card">
        <span>毛利率</span>
        <strong>{{ grossMargin }}</strong>
      </article>
      <article class="highlight-card">
        <span>净利润</span>
        <strong>{{ netProfit }}</strong>
      </article>
      <article class="highlight-card">
        <span>ROE</span>
        <strong>{{ roe }}</strong>
      </article>
    </div>

    <div class="summary-section">
      <h3>公司概况</h3>
      <div class="summary-row"><span>行业</span><strong>{{ stock?.industry || '--' }}</strong></div>
      <div class="summary-row"><span>上市日期</span><strong>{{ stock?.listingDate || '--' }}</strong></div>
      <div class="summary-row"><span>总市值</span><strong>{{ stock?.marketCap || '--' }}</strong></div>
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
  width: 100%;
  display: grid;
  gap: 22px;
}

.stock-heading h2 {
  margin: 14px 0 6px;
  font-size: 1.85rem;
  line-height: 1.15;
}

.stock-heading p {
  color: var(--color-text-secondary);
}

.highlight-grid {
  display: grid;
  gap: 12px;
}

.highlight-card {
  padding: 16px;
  border-radius: 18px;
  background: rgba(36, 87, 245, 0.06);
}

.highlight-card span {
  display: block;
  margin-bottom: 6px;
  color: var(--color-text-secondary);
  font-size: 0.82rem;
}

.highlight-card strong {
  font-size: 1.18rem;
  font-variant-numeric: tabular-nums;
}

.summary-section {
  display: grid;
  gap: 12px;
}

.summary-section h3 {
  font-size: 1rem;
}

.summary-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--color-border-light);
}

.summary-row span {
  color: var(--color-text-secondary);
}

.summary-row strong {
  font-variant-numeric: tabular-nums;
}

.year-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.year-item {
  min-height: 40px;
  padding: 0 14px;
  outline: 1px solid rgba(192, 199, 211, 0.3);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.8);
  color: var(--color-text-secondary);
  font-weight: 600;
}

.year-item.active {
  background: linear-gradient(135deg, var(--color-primary), #3d7cff);
  outline-color: transparent;
  color: #fff;
}
</style>
