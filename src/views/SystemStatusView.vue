<template>
  <main class="page page--wide layout-with-sidebar system-view">
    <WorkspaceSidebar />

    <section>
      <header class="system-head">
        <div>
          <h1>系统状态 (Admin Status)</h1>
          <p>监控全球 A 股数据链路与 AI 解析引擎实时效能。</p>
          <small class="source-line">数据源：{{ store.snapshot?.dataSource || 'akshare' }}</small>
        </div>
        <div class="system-actions">
          <span class="engine-pill">● 核心引擎：在线</span>
          <button class="btn btn-primary" type="button" @click="refresh">刷新状态</button>
        </div>
      </header>

      <div v-if="store.error && !store.snapshot" class="error-state">{{ store.error }}</div>

      <section v-else class="status-grid">
        <article class="status-card card card-pad">
          <span>股票基础库</span>
          <strong class="mono text-primary">{{ formatCount(store.snapshot?.stockCount) }}</strong>
          <em>{{ store.snapshot?.mode || 'mock' }}</em>
          <MiniSparkline :values="coverageSparkline" color="#b8d8ca" />
          <small>当前可检索 A 股基础信息数量</small>
        </article>

        <article class="status-card card card-pad">
          <span>财报数据覆盖</span>
          <strong class="mono">{{ formatCount(store.snapshot?.financialReportCount) }}</strong>
          <em class="text-success">已落库</em>
          <div class="progress-track"><span class="progress-fill" :style="{ width: financialCoverageWidth }"></span></div>
          <small>平均每只股票 {{ coverageValue('financialReportsPerStock') }} 份财报</small>
        </article>

        <article class="status-card card card-pad ai-load">
          <span>同步健康状态</span>
          <strong class="mono">{{ alertItems.length }}</strong>
          <em :class="alertItems.length ? 'warning' : 'text-success'">{{ alertItems.length ? '需关注' : '正常' }}</em>
          <div class="load-pair">
            <div><strong>行情快照</strong><span>{{ formatCount(store.snapshot?.quoteSnapshotCount) }}</span></div>
            <div><strong>观察列表</strong><span>{{ store.snapshot?.watchlistSize ?? '--' }}</span></div>
          </div>
          <small>最近成功同步：{{ latestSyncText }}</small>
        </article>
      </section>

      <section class="ops-layout">
        <article class="card card-pad sync-card">
          <div class="panel-title">
            <h2 class="section-title">A 股数据同步计划</h2>
            <span>最近成功：{{ latestSyncText }}</span>
          </div>
          <div v-if="store.loading && !store.snapshot" class="loading-state">正在加载系统状态...</div>
          <div v-else-if="!tasks.length" class="state-card">
            <strong>暂无同步任务记录</strong>
            <p>完成一次数据同步后，这里会显示后端返回的真实任务状态。</p>
          </div>
          <div v-else class="sync-list">
            <div v-for="task in tasks" :key="task.key" class="sync-row">
              <span class="task-icon">▤</span>
              <div>
                <strong>{{ taskNameMap[task.key] || task.name || task.key }}</strong>
                <p>{{ task.summary || task.source || '暂无任务摘要' }}</p>
              </div>
              <strong>{{ task.count || task.total || '--' }}</strong>
              <span class="tag" :class="statusClass(task.state)">{{ task.state || '等待中' }}</span>
            </div>
          </div>
        </article>

        <article class="card card-pad alert-card">
          <div class="alert-top">
            <h2>异常告警 (Alerts)</h2>
            <span>{{ alertItems.length }} 活跃</span>
          </div>
          <div v-if="!alertItems.length" class="alert-item ok">
            <strong>暂无活动告警</strong>
            <p>最近同步链路未返回失败原因或数据质量警告。</p>
          </div>
          <div v-for="item in alertItems" :key="item.title" class="alert-item" :class="item.level">
            <strong>{{ item.title }}</strong>
            <p>{{ item.message }}</p>
            <time>{{ item.time }}</time>
          </div>
        </article>

        <article class="terminal-card">
          <div class="terminal-bar"><span></span><span></span><span></span><strong>system_worker_v2.log</strong></div>
          <pre><code>{{ terminalLines.join('\n') }}</code></pre>
        </article>

        <article class="card card-pad data-card">
          <h2 class="section-title">数据完整度报告</h2>
          <div v-for="item in coverageRows" :key="item.label" class="coverage-row">
            <div>
              <span>{{ item.label }}</span>
              <strong>{{ item.value }}</strong>
            </div>
            <div class="progress-track">
              <span class="progress-fill" :style="{ width: item.width, background: item.color }"></span>
            </div>
          </div>
        </article>
      </section>
    </section>
  </main>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import MiniSparkline from '@/components/MiniSparkline.vue'
import WorkspaceSidebar from '@/components/WorkspaceSidebar.vue'
import { useSystemStatusStore } from '@/stores/system-status.js'
import { formatDateTime } from '@/utils/format.js'

const store = useSystemStatusStore()
const taskNameMap = {
  warmup: '启动预热',
  'stock-basics': '股票基础信息同步',
  quotes: '行情快照同步',
  'financial-reports': '财报数据同步'
}
const tasks = computed(() => store.tasks)
const latestSyncText = computed(() => formatDateTime(store.snapshot?.latestSuccessfulSyncAt) || '暂无记录')
const financialCoverageWidth = computed(() => {
  const stockCount = Number(store.snapshot?.stockCount || 0)
  const reportCount = Number(store.snapshot?.financialReportCount || 0)
  if (!stockCount || !reportCount) {
    return '0%'
  }

  return `${Math.min(100, Math.round((reportCount / Math.max(stockCount, 1)) * 100))}%`
})
const coverageSparkline = computed(() => {
  const stockCount = Number(store.snapshot?.stockCount || 0)
  const reportCount = Number(store.snapshot?.financialReportCount || 0)
  const quoteCount = Number(store.snapshot?.quoteSnapshotCount || 0)
  return stockCount || reportCount || quoteCount
    ? [stockCount, reportCount, quoteCount, Math.max(stockCount, reportCount, quoteCount)]
    : [0, 0, 0, 0]
})
const alertItems = computed(() => {
  const warnings = Array.isArray(store.snapshot?.dataQualityWarnings)
    ? store.snapshot.dataQualityWarnings.map((message, index) => ({
        title: `数据质量警告 ${index + 1}`,
        message,
        level: 'warn',
        time: latestSyncText.value
      }))
    : []

  if (store.snapshot?.latestFailureReason) {
    warnings.unshift({
      title: '最近同步失败',
      message: store.snapshot.latestFailureReason,
      level: 'danger',
      time: latestSyncText.value
    })
  }

  return warnings
})
const terminalLines = computed(() => {
  const logs = Array.isArray(store.recentLogs) ? store.recentLogs : []
  const realLines = logs.map((log) => {
    const time = formatDateTime(log.finishedAt || log.createTime || log.startedAt) || '--'
    const state = log.state || 'UNKNOWN'
    const name = log.taskName || log.key || 'sync-task'
    const detail = log.errorMessage || log.summary || '无摘要'
    return `[${state}] ${time} ${name}: ${detail}`
  })

  return realLines.length ? realLines : ['暂无同步日志，完成一次同步后将展示真实 worker 输出。']
})
const coverageRows = computed(() => {
  const snapshot = store.snapshot
  const coverage = snapshot?.dataCoverage || {}
  return [
    { label: 'A 股公司概况', value: `${formatCount(snapshot?.stockCount)} 条`, width: snapshot?.stockCount ? '100%' : '0%', color: '#2f9d62' },
    { label: '财报数据', value: `${formatCount(snapshot?.financialReportCount)} 条`, width: financialCoverageWidth.value, color: '#005ea1' },
    { label: '行情快照', value: `${formatCount(snapshot?.quoteSnapshotCount)} 条`, width: quoteCoverageWidth(coverage), color: '#005ea1' }
  ]
})

function statusClass(state) {
  if (['SUCCESS', '已完成'].includes(state)) {
    return 'tag-success'
  }
  if (['FAILED', '失败'].includes(state)) {
    return 'tag-danger'
  }
  return ''
}

function refresh() {
  store.fetchStatus(true).catch(() => {})
}

function formatCount(value) {
  return Number(value || 0).toLocaleString('zh-CN')
}

function coverageValue(key) {
  const value = store.snapshot?.dataCoverage?.[key]
  return value === undefined || value === null ? '--' : value
}

function quoteCoverageWidth(coverage) {
  const perStock = Number(coverage?.quoteSnapshotsPerStock || 0)
  if (!perStock) {
    return '0%'
  }

  return `${Math.min(100, Math.round(perStock * 10))}%`
}

onMounted(() => {
  store.fetchStatus().catch(() => {})
})
</script>

<style scoped>
.system-head {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 30px;
}

.system-head h1 {
  margin: 0 0 8px;
  font-size: 32px;
}

.system-head p {
  margin: 0;
  color: var(--color-text-secondary);
}

.source-line {
  display: block;
  margin-top: 10px;
  color: var(--color-text-muted);
}

.system-actions {
  display: flex;
  align-items: start;
  gap: 14px;
}

.engine-pill {
  padding: 12px 20px;
  background: #fff;
  color: var(--color-success);
  box-shadow: var(--shadow-card);
}

.status-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 2.1fr;
  gap: 28px;
  margin-bottom: 34px;
}

.status-card {
  min-height: 208px;
  display: grid;
  gap: 12px;
}

.status-card > span,
.status-card small {
  color: var(--color-text-secondary);
}

.status-card > strong {
  font-size: 46px;
  line-height: 1;
}

.status-card em {
  font-style: normal;
  color: var(--color-success);
}

.status-card .warning {
  color: var(--color-warning);
}

.ai-load {
  border-left: 4px solid var(--color-primary);
}

.load-pair {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.load-pair div {
  padding: 18px;
  background: #f2f5f9;
}

.load-pair strong,
.load-pair span {
  display: block;
}

.load-pair span {
  margin-top: 4px;
  font-size: 20px;
  font-weight: 800;
}

.ops-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(340px, 0.7fr);
  gap: 28px;
}

.sync-list {
  display: grid;
  gap: 18px;
}

.state-card {
  display: grid;
  gap: 10px;
  padding: 28px;
  border: 1px dashed var(--color-border);
  background: #f7f9fb;
  color: var(--color-text-secondary);
}

.state-card strong {
  color: var(--color-text-primary);
}

.sync-row {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) auto auto;
  gap: 18px;
  align-items: center;
}

.task-icon {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  background: #f0f4f8;
  color: var(--color-primary);
}

.sync-row p {
  margin: 4px 0 0;
  color: var(--color-text-secondary);
}

.alert-card {
  border-top: 4px solid var(--color-danger);
}

.alert-top {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
}

.alert-top h2 {
  margin: 0;
}

.alert-top span {
  padding: 8px 12px;
  background: #fdebed;
  color: var(--color-danger);
}

.alert-item {
  padding: 18px;
  margin-top: 16px;
}

.alert-item.danger {
  background: #fff0f1;
  color: #7a1d25;
}

.alert-item.warn {
  background: #fff8e7;
  color: #7a5217;
}

.alert-item.ok {
  background: #eef8f2;
  color: #235b3a;
}

.alert-item p {
  line-height: 1.6;
}

.alert-item time,
.alert-item a {
  color: var(--color-text-secondary);
}

.terminal-card {
  overflow: hidden;
  background: #2f3636;
  color: #d4e1e1;
  border-radius: 8px;
  box-shadow: var(--shadow-card);
}

.terminal-bar {
  height: 48px;
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 0 24px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.terminal-bar span {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #d9343a;
}

.terminal-bar span:nth-child(2) {
  background: #e3a51f;
}

.terminal-bar span:nth-child(3) {
  background: #35a56a;
}

.terminal-bar strong {
  margin-left: auto;
  color: rgba(255, 255, 255, 0.45);
  font-family: monospace;
}

pre {
  margin: 0;
  padding: 26px 32px;
  overflow-x: auto;
  line-height: 1.9;
}

.data-card {
  display: grid;
  gap: 24px;
}

.coverage-row {
  display: grid;
  gap: 10px;
}

.coverage-row div:first-child {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.coverage-row span {
  color: var(--color-text-secondary);
}

@media (max-width: 1120px) {
  .status-grid,
  .ops-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .system-head,
  .system-actions,
  .sync-row {
    grid-template-columns: 1fr;
    flex-direction: column;
  }
}
</style>
