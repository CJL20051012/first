<template>
  <section class="card ai-panel">
    <header class="ai-header">
      <div>
        <span class="pill-badge">AI 智能解读</span>
        <h3 class="ai-title">把数字翻译成更容易理解的经营结论</h3>
        <p class="ai-hint">当前维度：{{ selectedYear }} 年 · {{ tabName }}</p>
      </div>
      <button class="ghost-btn" type="button" @click="$emit('regenerate')">重新生成</button>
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
.ai-panel {
  display: grid;
  gap: 18px;
}

.ai-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.ai-title {
  margin: 12px 0 8px;
  font-size: 1.2rem;
  font-weight: 700;
}

.ai-hint,
.ai-empty {
  color: var(--color-text-secondary);
  font-size: 0.94rem;
}

.ai-loading {
  display: grid;
  gap: 12px;
}

.skeleton-line {
  height: 14px;
  border-radius: 999px;
  background: linear-gradient(90deg, #edf2f7 25%, #dde6f4 50%, #edf2f7 75%);
  background-size: 200% 100%;
  animation: shimmer 1.5s infinite;
}

.skeleton-line.short {
  width: 62%;
}

.ai-content {
  white-space: pre-wrap;
  color: var(--color-text-primary);
  line-height: 1.9;
}

@keyframes shimmer {
  0% {
    background-position: 200% 0;
  }

  100% {
    background-position: -200% 0;
  }
}

@media (max-width: 768px) {
  .ai-header {
    flex-direction: column;
  }
}
</style>
