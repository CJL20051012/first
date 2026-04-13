<template>
  <section class="card">
    <div class="section-header">
      <div>
        <h3 class="section-title">财务数据明细</h3>
        <p class="section-subtitle">按当前年份查看核心指标的具体数值。</p>
      </div>
    </div>

    <div v-if="loading" class="status-block">正在加载财务数据...</div>
    <div v-else-if="error" class="status-block error">{{ error }}</div>
    <div v-else-if="!financial" class="status-block">当前年份暂无财务数据</div>
    <div v-else class="surface-table">
      <table>
        <thead>
          <tr>
            <th>指标</th>
            <th>数值</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in rows" :key="item.label">
            <td>{{ item.label }}</td>
            <td>{{ item.value }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>

<script setup>
defineProps({
  financial: { type: Object, default: null },
  rows: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' }
})
</script>

<style scoped>
.surface-table td:last-child {
  font-variant-numeric: tabular-nums;
}
</style>
