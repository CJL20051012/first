<template>
  <div class="page-container page-shell system-status-view">
    <section class="page-hero">
      <div class="page-hero__content">
        <span class="pill-badge">系统状态</span>
        <h1>把 warmup、基础信息、行情与财报同步任务的最近状态放到一张运维面板上。</h1>
        <p>页面读取的是后端整理过的同步状态 DTO，而不是直接透传 Actuator 原始结构。</p>
      </div>
    </section>

    <section v-if="systemStore.loading && !systemStore.snapshot" class="status-block">
      正在加载系统状态...
    </section>
    <section v-else-if="systemStore.error && !systemStore.snapshot" class="status-block error">
      {{ systemStore.error }}
    </section>
    <template v-else-if="systemStore.snapshot">
      <section class="stats-grid">
        <article class="stats-card">
          <span>运行模式</span>
          <strong>{{ systemStore.snapshot.mode }}</strong>
        </article>
        <article class="stats-card">
          <span>数据源</span>
          <strong>{{ systemStore.snapshot.dataSource }}</strong>
        </article>
        <article class="stats-card">
          <span>股票基础信息</span>
          <strong>{{ systemStore.snapshot.stockCount }}</strong>
        </article>
        <article class="stats-card">
          <span>财报快照</span>
          <strong>{{ systemStore.snapshot.financialReportCount }}</strong>
        </article>
        <article class="stats-card">
          <span>行情快照</span>
          <strong>{{ systemStore.snapshot.quoteSnapshotCount }}</strong>
        </article>
        <article class="stats-card">
          <span>观察池规模</span>
          <strong>{{ systemStore.snapshot.watchlistSize }}</strong>
        </article>
        <article class="stats-card">
          <span>最近成功同步</span>
          <strong>{{ formatDateTime(systemStore.snapshot.latestSuccessfulSyncAt) || '--' }}</strong>
        </article>
      </section>

      <section class="card">
        <div class="section-header">
          <div>
            <h2 class="section-title">数据覆盖与质量</h2>
            <p class="section-subtitle">用于判断当前数据链路是否足够支撑搜索、选股和报告演示。</p>
          </div>
        </div>

        <div class="coverage-grid">
          <span>每股财报覆盖：{{ coverageValue('financialReportsPerStock') }}</span>
          <span>每股行情覆盖：{{ coverageValue('quoteSnapshotsPerStock') }}</span>
          <span>最近失败原因：{{ systemStore.snapshot.latestFailureReason || '--' }}</span>
        </div>
        <div v-if="systemStore.snapshot.dataQualityWarnings?.length" class="quality-list">
          <p v-for="warning in systemStore.snapshot.dataQualityWarnings" :key="warning">
            {{ warning }}
          </p>
        </div>
      </section>

      <section class="card">
        <div class="section-header">
          <div>
            <h2 class="section-title">同步任务状态</h2>
            <p class="section-subtitle">关注每个任务最近一次启动、成功和失败情况。</p>
          </div>
          <button class="ghost-btn" type="button" @click="refresh">刷新</button>
        </div>

        <div class="task-grid">
          <article v-for="task in systemStore.tasks" :key="task.key" class="task-card interactive-card">
            <div class="task-card__head">
              <strong>{{ taskNameMap[task.key] || task.key }}</strong>
              <span class="pill-badge" :class="statusClass(task.state)">{{ task.state || 'IDLE' }}</span>
            </div>
            <p>最近开始：{{ formatDateTime(task.lastStartedAt) || '--' }}</p>
            <p>最近成功：{{ formatDateTime(task.lastSucceededAt) || '--' }}</p>
            <p>最近失败：{{ formatDateTime(task.lastFailedAt) || '--' }}</p>
            <p>摘要：{{ task.summary || '--' }}</p>
            <p>失败原因：{{ task.lastError || '--' }}</p>
          </article>
        </div>
      </section>

      <section class="card">
        <div class="section-header">
          <div>
            <h2 class="section-title">最近运行日志</h2>
            <p class="section-subtitle">用于答辩展示与排查同步问题。</p>
          </div>
        </div>

        <div v-if="!systemStore.recentLogs.length" class="empty-state-card">
          <strong>最近还没有任务日志</strong>
          <p>同步任务执行后，这里会展示最近运行记录。</p>
        </div>
        <div v-else class="surface-table">
          <table>
            <thead>
              <tr>
                <th>任务</th>
                <th>状态</th>
                <th>开始时间</th>
                <th>结束时间</th>
                <th>摘要</th>
                <th>失败原因</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="log in systemStore.recentLogs" :key="`${log.taskName}-${log.createTime}`">
                <td>{{ taskNameMap[log.taskName] || log.taskName }}</td>
                <td>{{ log.state }}</td>
                <td>{{ formatDateTime(log.startedAt) || '--' }}</td>
                <td>{{ formatDateTime(log.finishedAt) || '--' }}</td>
                <td>{{ log.summary || '--' }}</td>
                <td>{{ log.errorMessage || '--' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useSystemStatusStore } from '@/stores/system-status.js'
import { formatDateTime } from '@/utils/format.js'

const systemStore = useSystemStatusStore()
const taskNameMap = {
  warmup: '启动预热',
  'stock-basics': '股票基础信息同步',
  quotes: '行情快照同步',
  'financial-reports': '财报同步'
}

function statusClass(state) {
  return state === 'SUCCESS' ? 'success' : state === 'FAILED' ? 'danger' : ''
}

function refresh() {
  systemStore.fetchStatus(true).catch(() => {})
}

function coverageValue(key) {
  const value = systemStore.snapshot?.dataCoverage?.[key]
  return value == null || value === '' ? '--' : value
}

onMounted(() => {
  systemStore.fetchStatus().catch(() => {})
})
</script>

<style scoped>
.system-status-view {
  gap: 22px;
}

.task-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.coverage-grid,
.quality-list {
  display: grid;
  gap: 10px;
  color: var(--color-text-secondary);
}

.coverage-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.quality-list {
  margin-top: 14px;
}

.task-card {
  display: grid;
  gap: 10px;
}

.task-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.pill-badge.success {
  background: rgba(15, 157, 110, 0.1);
  color: #0f9f6e;
}

.pill-badge.danger {
  background: rgba(217, 48, 54, 0.1);
  color: #d93036;
}

@media (max-width: 768px) {
  .task-grid,
  .coverage-grid {
    grid-template-columns: 1fr;
  }
}
</style>
