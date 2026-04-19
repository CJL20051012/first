<template>
  <section class="card trend-panel">
    <div class="panel-header">
      <div>
        <h3 class="section-title">财务趋势</h3>
        <p class="section-subtitle">围绕收入、利润与经营质量观察公司近年的变化。</p>
      </div>
      <div class="tab-list">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          class="tab-item"
          :class="{ active: selectedTab === tab.key }"
          type="button"
          @click="$emit('select-tab', tab.key)"
        >
          {{ tab.label }}
        </button>
      </div>
    </div>

    <div v-if="loading" class="status-block">正在加载财务趋势...</div>
    <div v-else-if="error" class="status-block error">{{ error }}</div>
    <ChartWrapper v-else-if="hasData" :option="option" height="400px" />
    <div v-else class="status-block">暂无财务趋势数据</div>
  </section>
</template>

<script setup>
import ChartWrapper from '@/components/ChartWrapper.vue'

defineProps({
  tabs: { type: Array, default: () => [] },
  selectedTab: { type: String, required: true },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  hasData: { type: Boolean, default: false },
  option: { type: Object, default: () => ({}) }
})

defineEmits(['select-tab'])
</script>

<style scoped>
.trend-panel {
  display: grid;
  gap: 16px;
}

.panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.tab-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tab-item {
  min-height: 40px;
  padding: 0 14px;
  outline: 1px solid rgba(192, 199, 211, 0.3);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.75);
  color: var(--color-text-secondary);
  font-weight: 600;
}

.tab-item.active {
  background: linear-gradient(135deg, var(--color-primary), #3d7cff);
  outline-color: transparent;
  color: #fff;
  box-shadow: 0 12px 24px rgba(36, 87, 245, 0.22);
}

@media (max-width: 768px) {
  .panel-header {
    flex-direction: column;
  }
}
</style>
