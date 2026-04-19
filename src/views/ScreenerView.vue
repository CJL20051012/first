<template>
  <main class="page page--wide layout-with-sidebar screener-view">
    <WorkspaceSidebar>
      <div class="workspace-section">
        <div class="workspace-section__head">
          <div>
            <p class="workspace-section__eyebrow">Screener</p>
            <strong>当前筛选方案</strong>
          </div>
          <span class="workspace-section__badge">{{ rows.length ? '已生成结果' : '等待筛选' }}</span>
        </div>

        <div class="workspace-metrics">
          <article class="workspace-metric workspace-metric--market">
            <span class="workspace-metric__label">市场范围</span>
            <strong>{{ activeMarket }}</strong>
            <small>{{ store.filters.market ? '当前聚焦更窄候选池，便于快速筛选。' : '覆盖沪深主板、创业板与科创板。' }}</small>
          </article>
          <article class="workspace-metric workspace-metric--count">
            <span class="workspace-metric__label">结果数量</span>
            <strong>{{ total }}</strong>
            <small>{{ rows.length ? '候选结果会随因子与排序实时刷新。' : '设置筛选因子后会在这里生成候选池。' }}</small>
          </article>
        </div>

        <ul class="workspace-list">
          <li>
            <strong>行业限制</strong>
            <span>{{ store.filters.industry || '全部行业' }}</span>
          </li>
          <li>
            <strong>估值区间</strong>
            <span>{{ peSummary }}</span>
          </li>
          <li>
            <strong>活跃因子</strong>
            <span>{{ factorSummary }}</span>
          </li>
        </ul>

        <ul v-if="activeFactorChips.length" class="workspace-chip-list">
          <li v-for="chip in activeFactorChips" :key="chip">{{ chip }}</li>
        </ul>
      </div>
    </WorkspaceSidebar>

    <section>
      <header class="page-head">
        <div>
          <h1>智能选股中心</h1>
          <p>把估值、盈利、成长、负债和综合评分一起纳入筛选，生成可直接继续跟踪的候选名单。</p>
        </div>
        <div class="head-actions">
          <button class="btn btn-muted" type="button" @click="saveCurrentPlan">保存当前方案</button>
          <button class="btn btn-primary" type="button" @click="exportResults">导出结果</button>
        </div>
      </header>

      <div class="screener-layout">
        <section class="filter-panel card card-pad">
          <div class="filter-row">
            <label>
              <strong>市场 / MARKET</strong>
              <div class="segmented">
                <button
                  v-for="market in markets"
                  :key="market.label"
                  :class="{ active: activeMarket === market.label }"
                  type="button"
                  @click="selectMarket(market)"
                >
                  {{ market.label }}
                </button>
              </div>
            </label>

            <label>
              <strong>行业 / SECTOR</strong>
              <select v-model="store.filters.industry" class="select">
                <option value="">全部行业</option>
                <option>白酒</option>
                <option>锂电池</option>
                <option>人工智能</option>
                <option>保险</option>
              </select>
            </label>
          </div>

          <div class="factor-grid">
            <label>
              <span>市盈率 (PE / TTM)</span>
              <div class="range-inputs">
                <input v-model="store.filters.minPe" class="field" placeholder="Min" />
                <input v-model="store.filters.maxPe" class="field" placeholder="Max" />
              </div>
            </label>

            <label>
              <span>ROE / %</span>
              <input v-model="store.filters.minRoe" class="field" placeholder="15 以上" />
            </label>

            <label>
              <span>营收同比 / %</span>
              <input v-model="store.filters.minYoyRevenue" class="field" placeholder="20 以上" />
            </label>

            <label>
              <span>净利润同比 / %</span>
              <input v-model="store.filters.minYoyNetProfit" class="field" placeholder="15 以上" />
            </label>

            <label>
              <span>资产负债率上限 / %</span>
              <input v-model="store.filters.maxDebtRatio" class="field" placeholder="60 以下" />
            </label>

            <label>
              <span>综合评分下限</span>
              <input v-model="store.filters.minFactorScore" class="field" placeholder="70 以上" />
            </label>
          </div>
        </section>

        <aside class="quick-panel">
          <section class="card card-pad">
            <h2>热门方案</h2>
            <div class="quick-tags">
              <button v-for="tag in quickTags" :key="tag.label" type="button" @click="applyQuickTag(tag)">
                {{ tag.label }}
              </button>
            </div>
          </section>

          <section class="card card-pad factor-card">
            <h2>当前因子概览</h2>
            <p>营收增长阈值 <strong>{{ store.filters.minYoyRevenue || '--' }}</strong></p>
            <div class="progress-track">
              <span class="progress-fill" :style="{ width: progressWidth(store.filters.minYoyRevenue, 40) }"></span>
            </div>

            <p>综合评分阈值 <strong>{{ store.filters.minFactorScore || '--' }}</strong></p>
            <div class="progress-track">
              <span class="progress-fill" :style="{ width: progressWidth(store.filters.minFactorScore, 100) }"></span>
            </div>
          </section>
        </aside>
      </div>

      <section class="result-table card">
        <div class="result-head">
          <strong>筛选结果 ({{ total }})</strong>
          <span>当前按 {{ sortLabel }} 排序</span>
          <button class="btn btn-primary" type="button" @click="runScreener">刷新筛选</button>
        </div>

        <div v-if="store.loading" class="loading-state">正在执行选股模型...</div>
        <div v-else-if="store.error" class="state-card state-card--error">
          <strong>筛选结果加载失败</strong>
          <p>{{ store.error }}</p>
          <button class="btn btn-primary" type="button" @click="runScreener">重试</button>
        </div>
        <div v-else-if="!rows.length" class="state-card">
          <strong>暂无符合条件的股票</strong>
          <p>可以适当放宽评分、成长或负债限制后重新筛选。</p>
        </div>
        <div v-else class="surface-table">
          <table>
            <thead>
              <tr>
                <th class="cursor-pointer" @click="toggleSort('code')">代码</th>
                <th class="cursor-pointer" @click="toggleSort('name')">简称</th>
                <th>最新价</th>
                <th class="cursor-pointer" @click="toggleSort('change')">涨跌幅</th>
                <th class="cursor-pointer" @click="toggleSort('pe')">PE</th>
                <th class="cursor-pointer" @click="toggleSort('roe')">ROE</th>
                <th class="cursor-pointer" @click="toggleSort('yoyRevenue')">营收同比</th>
                <th class="cursor-pointer" @click="toggleSort('yoyNetProfit')">净利同比</th>
                <th class="cursor-pointer" @click="toggleSort('factorScore')">综合评分</th>
                <th>行业</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="stock in rows" :key="stock.code">
                <td>
                  <RouterLink :to="`/stock/${stock.code}`">{{ stock.symbol || formatStockSymbol(stock.code) }}</RouterLink>
                </td>
                <td>{{ stock.name }}</td>
                <td>{{ formatPrice(stock.price) }}</td>
                <td :class="Number(stock.change) >= 0 ? 'text-success' : 'text-danger'">
                  {{ formatPercent(stock.change) }}
                </td>
                <td>{{ formatCell(stock.pe) }}</td>
                <td>{{ formatCell(stock.roe) }}</td>
                <td>{{ formatCell(stock.yoyRevenue) }}</td>
                <td>{{ formatCell(stock.yoyNetProfit) }}</td>
                <td>{{ stock.score ?? stock.factorScore ?? '--' }}</td>
                <td>{{ stock.industry || '--' }}</td>
                <td><RouterLink :to="`/stock/${stock.code}`">分析</RouterLink></td>
              </tr>
            </tbody>
          </table>

          <div v-if="store.totalPages > 1" class="pagination">
            <button class="btn btn-muted" type="button" :disabled="store.filters.page <= 1" @click="changePage(store.filters.page - 1)">
              上一页
            </button>
            <span>{{ store.filters.page }} / {{ store.totalPages }}</span>
            <button class="btn btn-muted" type="button" :disabled="store.filters.page >= store.totalPages" @click="changePage(store.filters.page + 1)">
              下一页
            </button>
          </div>
        </div>
      </section>
    </section>
  </main>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import WorkspaceSidebar from '@/components/WorkspaceSidebar.vue'
import { useScreenerStore } from '@/stores/screener.js'
import { downloadText, toCsv } from '@/utils/download.js'
import { formatStockSymbol } from '@/utils/format.js'
import { readLocalState, writeLocalState } from '@/utils/local-state.js'
import { notifyError, notifyInfo, notifySuccess } from '@/utils/notify.js'

const store = useScreenerStore()

const markets = [
  { label: '全部 A 股', value: '' },
  { label: '沪深主板', value: '主板' },
  { label: '创业板', value: '创业板' },
  { label: '科创板', value: '科创板' }
]

const quickTags = [
  {
    label: '白马绩优',
    filters: { industry: '白酒', minRoe: '20', minYoyRevenue: '10', minFactorScore: '75' }
  },
  {
    label: '低估值蓝筹',
    filters: { industry: '', minRoe: '10', maxPe: '18', maxDebtRatio: '65' }
  },
  {
    label: '高股息稳健',
    filters: { industry: '保险', minRoe: '10', maxDebtRatio: '70', minFactorScore: '65' }
  },
  {
    label: '专精特新',
    filters: { industry: '人工智能', minRoe: '15', minYoyRevenue: '20', minYoyNetProfit: '15' }
  }
]

const rows = computed(() => store.results)
const total = computed(() => store.total || rows.value.length)
const activeMarket = computed(() => {
  return markets.find((market) => market.value === store.filters.market)?.label || markets[0].label
})
const peSummary = computed(() => {
  const min = store.filters.minPe || '--'
  const max = store.filters.maxPe || '--'
  return `${min} ~ ${max}`
})
const factorSummary = computed(() => {
  const values = []
  if (store.filters.minRoe) {
    values.push(`ROE >= ${store.filters.minRoe}%`)
  }
  if (store.filters.minYoyRevenue) {
    values.push(`营收同比 >= ${store.filters.minYoyRevenue}%`)
  }
  if (store.filters.minYoyNetProfit) {
    values.push(`净利同比 >= ${store.filters.minYoyNetProfit}%`)
  }
  if (store.filters.maxDebtRatio) {
    values.push(`资产负债率 <= ${store.filters.maxDebtRatio}%`)
  }
  if (store.filters.minFactorScore) {
    values.push(`综合评分 >= ${store.filters.minFactorScore}`)
  }
  return values.length ? values.join('，') : '当前未设置额外因子'
})
const activeFactorChips = computed(() => {
  const chips = []
  if (store.filters.market) {
    chips.push(activeMarket.value)
  }
  if (store.filters.industry) {
    chips.push(store.filters.industry)
  }
  if (store.filters.minPe || store.filters.maxPe) {
    chips.push(`PE ${peSummary.value}`)
  }
  if (store.filters.minRoe) {
    chips.push(`ROE ${store.filters.minRoe}%`)
  }
  if (store.filters.minYoyRevenue) {
    chips.push(`营收同比 ${store.filters.minYoyRevenue}%`)
  }
  if (store.filters.minYoyNetProfit) {
    chips.push(`净利同比 ${store.filters.minYoyNetProfit}%`)
  }
  if (store.filters.maxDebtRatio) {
    chips.push(`资产负债率 ${store.filters.maxDebtRatio}%`)
  }
  if (store.filters.minFactorScore) {
    chips.push(`综合评分 ${store.filters.minFactorScore}`)
  }
  return chips
})
const sortLabel = computed(() => {
  const mapping = {
    code: '代码',
    name: '名称',
    change: '涨跌幅',
    pe: 'PE',
    roe: 'ROE',
    yoyRevenue: '营收同比',
    yoyNetProfit: '净利同比',
    factorScore: '综合评分'
  }
  return mapping[store.filters.sortBy] || '综合评分'
})

function runScreener() {
  store.setPage(1)
  store.fetchResults().catch((error) => {
    notifyError(error?.message || '筛选结果加载失败，请稍后重试')
  })
}

function selectMarket(market) {
  store.updateFilter('market', market.value)
  runScreener()
}

function applyQuickTag(tag) {
  const defaults = {
    industry: '',
    minRoe: '',
    maxDebtRatio: '',
    minYoyRevenue: '',
    minYoyNetProfit: '',
    minFactorScore: '',
    minPe: '',
    maxPe: ''
  }

  Object.entries({ ...defaults, ...(tag.filters || {}) }).forEach(([key, value]) => {
    store.updateFilter(key, value ?? '')
  })
  notifyInfo(`已应用“${tag.label}”方案`)
  runScreener()
}

function toggleSort(field) {
  if (store.filters.sortBy === field) {
    store.updateFilter('order', store.filters.order === 'asc' ? 'desc' : 'asc')
  } else {
    store.updateFilter('sortBy', field)
    store.updateFilter('order', 'desc')
  }
  store.setPage(1)
  store.fetchResults().catch((error) => {
    notifyError(error?.message || '筛选结果加载失败，请稍后重试')
  })
}

function changePage(page) {
  store.setPage(page)
  store.fetchResults().catch((error) => {
    notifyError(error?.message || '筛选结果加载失败，请稍后重试')
  })
}

function saveCurrentPlan() {
  const plans = readLocalState('financial-assistant:screener-plans', [])
  const plan = {
    id: Date.now(),
    name: `${activeMarket.value} ${store.filters.industry || '全部行业'}方案`,
    market: store.filters.market,
    peMin: store.filters.minPe,
    peMax: store.filters.maxPe,
    filters: { ...store.filters }
  }

  if (writeLocalState('financial-assistant:screener-plans', [plan, ...plans].slice(0, 8))) {
    notifySuccess('当前选股方案已保存')
  } else {
    notifyError('保存失败，请检查浏览器存储权限')
  }
}

function exportResults() {
  if (!rows.value.length) {
    notifyInfo('当前没有可导出的筛选结果')
    return
  }

  const csv = toCsv(rows.value, [
    { label: '代码', value: (row) => row.symbol || formatStockSymbol(row.code) },
    { label: '简称', value: (row) => row.name },
    { label: '最新价', value: (row) => row.price },
    { label: '涨跌幅', value: (row) => row.change },
    { label: 'PE', value: (row) => row.pe },
    { label: 'ROE', value: (row) => row.roe },
    { label: '营收同比', value: (row) => row.yoyRevenue },
    { label: '净利同比', value: (row) => row.yoyNetProfit },
    { label: '综合评分', value: (row) => row.score ?? row.factorScore },
    { label: '行业', value: (row) => row.industry }
  ])

  downloadText('智能选股结果.csv', `\uFEFF${csv}`, 'text/csv;charset=utf-8')
  notifySuccess('筛选结果已开始下载')
}

function formatCell(value) {
  if (value === null || value === undefined || value === '') {
    return '--'
  }

  const numeric = Number(value)
  return Number.isFinite(numeric) ? numeric.toFixed(2) : String(value)
}

function formatPrice(value) {
  const numeric = Number(value)
  return Number.isFinite(numeric) ? numeric.toFixed(2) : '--'
}

function formatPercent(value) {
  const numeric = Number(value)
  if (!Number.isFinite(numeric)) {
    return '--'
  }

  return `${numeric >= 0 ? '+' : ''}${numeric.toFixed(2)}%`
}

function progressWidth(value, max) {
  const numeric = Number(value)
  if (!Number.isFinite(numeric) || !max) {
    return '0%'
  }

  return `${Math.max(0, Math.min(100, Math.round((numeric / max) * 100)))}%`
}

onMounted(runScreener)
</script>

<style scoped>
.page-head {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 34px;
}

.page-head h1 {
  margin: 0 0 10px;
  font-size: 34px;
}

.page-head p {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 16px;
}

.head-actions {
  display: flex;
  align-items: start;
  gap: 14px;
}

.screener-view :deep(.workspace-metrics) {
  align-items: stretch;
}

.screener-view :deep(.workspace-metric) {
  display: grid;
  gap: 8px;
  align-content: start;
  min-height: 136px;
}

.screener-view :deep(.workspace-metric__label) {
  margin-top: 0;
  color: var(--color-text-secondary);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.screener-view :deep(.workspace-metric strong) {
  font-size: 30px;
  line-height: 1.1;
  letter-spacing: -0.02em;
}

.screener-view :deep(.workspace-metric small) {
  color: var(--color-text-secondary);
  font-size: 12px;
  line-height: 1.6;
}

.screener-view :deep(.workspace-metric--market strong) {
  font-size: 28px;
}

.screener-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 28px;
  margin-bottom: 36px;
  align-items: start;
}

.filter-panel {
  display: grid;
  gap: 28px;
  background: #f0f2f5;
  box-shadow: none;
}

.filter-row,
.factor-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 24px;
}

.factor-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

label strong,
label span {
  display: block;
  margin-bottom: 12px;
  color: var(--color-text-secondary);
  font-size: 12px;
  letter-spacing: 0.08em;
}

.segmented,
.range-inputs {
  display: flex;
  gap: 12px;
}

.segmented button {
  min-height: 40px;
  border: 0;
  padding: 0 18px;
  border-radius: 14px;
  background: #fff;
  color: var(--color-text-secondary);
}

.segmented .active {
  background: var(--color-primary);
  color: #fff;
}

.field,
.select {
  width: 100%;
}

.quick-panel {
  display: grid;
  gap: 24px;
  align-content: start;
}

.quick-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.quick-tags button {
  border: 0;
  border-radius: 12px;
  padding: 10px 12px;
  background: #e9edf3;
  color: var(--color-text-secondary);
}

.factor-card p {
  display: flex;
  justify-content: space-between;
  margin: 12px 0 8px;
}

.result-head {
  display: flex;
  align-items: center;
  gap: 22px;
  padding: 22px 28px;
  border-bottom: 1px solid var(--color-border-light);
}

.result-head span {
  color: var(--color-text-secondary);
}

.result-head .btn {
  margin-left: auto;
}

.loading-state {
  padding: 32px 28px;
  color: var(--color-text-secondary);
}

.state-card {
  display: grid;
  gap: 12px;
  padding: 34px;
  border: 1px dashed var(--color-border);
  background: #f7f9fb;
  color: var(--color-text-secondary);
}

.state-card strong {
  color: var(--color-text-primary);
  font-size: 18px;
}

.state-card .btn {
  justify-self: start;
}

.state-card--error {
  border-color: rgba(181, 24, 34, 0.28);
  background: #fff8f8;
}

.surface-table a {
  color: var(--color-primary);
  font-weight: 700;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
}

@media (max-width: 1120px) {
  .screener-layout,
  .filter-row,
  .factor-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .page-head,
  .head-actions,
  .result-head {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
