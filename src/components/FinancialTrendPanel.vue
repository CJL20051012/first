<template>
  <section class="card">
    <div class="panel-header">
      <h3>财务趋势</h3>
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
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.tab-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tab-item {
  padding: 8px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  color: var(--color-text-secondary);
}

.tab-item.active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
}
</style>
