<template>
  <section class="card">
    <h3 class="table-title">财务数据明细</h3>

    <div v-if="loading" class="status-block">正在加载财务数据...</div>
    <div v-else-if="error" class="status-block error">{{ error }}</div>
    <div v-else-if="!financial" class="status-block">当前年份暂无财务数据</div>
    <table v-else class="data-table">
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
.table-title {
  margin-bottom: 16px;
}

.data-table {
  width: 100%;
}

.data-table th,
.data-table td {
  padding: 12px 16px;
  text-align: left;
  border-bottom: 1px solid var(--color-border-light);
}

.data-table th {
  color: var(--color-text-secondary);
  font-weight: 600;
}
</style>
