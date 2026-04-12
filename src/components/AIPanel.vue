<template>
  <section class="ai-panel card">
    <header class="ai-header">
      <div>
        <h3 class="ai-title">AI 智能解读</h3>
        <p class="ai-hint">当前查看：{{ selectedYear }} 年 · {{ tabName }}</p>
      </div>
      <button class="regenerate-btn" type="button" @click="$emit('regenerate')">重新生成</button>
    </header>

    <div v-if="loading" class="ai-loading" data-testid="ai-loading">
      <div class="skeleton-line"></div>
      <div class="skeleton-line short"></div>
      <div class="skeleton-line"></div>
    </div>
    <p v-else-if="content" class="ai-content" data-testid="ai-content">{{ content }}</p>
    <p v-else class="ai-empty">{{ error || '暂无 AI 解读' }}</p>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useStockStore } from '@/stores/stock.js'

defineProps({
  content: { type: String, default: '' },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' }
})

defineEmits(['regenerate'])

const stockStore = useStockStore()

const tabNameMap = {
  profitability: '盈利能力',
  solvency: '偿债能力',
  operation: '运营能力',
  cashflow: '现金流'
}

const selectedYear = computed(() => stockStore.selectedYear)
const tabName = computed(() => tabNameMap[stockStore.selectedTab] || stockStore.selectedTab)
</script>

<style scoped>
.ai-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.ai-title {
  font-size: 18px;
  font-weight: 700;
  margin-bottom: 4px;
}

.ai-hint,
.ai-empty {
  color: var(--color-text-secondary);
  font-size: 14px;
}

.ai-loading {
  display: grid;
  gap: 12px;
}

.skeleton-line {
  height: 14px;
  border-radius: 4px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: shimmer 1.5s infinite;
}

.skeleton-line.short {
  width: 60%;
}

.ai-content {
  white-space: pre-wrap;
  line-height: 1.8;
}

.regenerate-btn {
  padding: 8px 14px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  color: var(--color-text-secondary);
}

@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
</style>
