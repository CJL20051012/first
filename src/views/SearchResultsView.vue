<template>
  <main class="page page--wide layout-with-sidebar search-view">
    <aside class="filter-sidebar card card-pad">
      <h2>筛选条件</h2>

      <section>
        <h3>行业板块</h3>
        <label v-for="item in industries" :key="item" class="sidebar-check">
          <input v-model="selectedIndustries" type="checkbox" :value="item" />
          <span>{{ item }}</span>
        </label>
      </section>

      <section>
        <h3>市场范围</h3>
        <button class="btn btn-ghost" type="button" @click="marketOnly = !marketOnly">
          {{ marketOnly ? '仅 A 股' : '全部市场' }}
        </button>
      </section>

      <section>
        <h3>发布时间</h3>
        <select v-model.number="dateRange" class="select">
          <option :value="30">最近 30 天</option>
          <option :value="90">最近 90 天</option>
        </select>
      </section>

      <div class="pro-card">
        <strong>搜索说明</strong>
        <p>观点和已保存研报会一起参与匹配，方便继续跟踪同一主题下的股票、结论和历史快照。</p>
      </div>
    </aside>

    <section>
      <header class="search-head">
        <div>
          <h1>“{{ keyword || '人工智能' }}”</h1>
          <p>共找到 {{ totalCount }} 项匹配结果</p>
        </div>
      </header>

      <nav class="tabs">
        <button
          v-for="tab in resultTabs"
          :key="tab.key"
          :class="{ active: activeTab === tab.key }"
          type="button"
          @click="activeTab = tab.key"
        >
          {{ tab.label }}
        </button>
      </nav>

      <section v-if="showStockSection">
        <div class="block-head">
          <h2>相关个股</h2>
          <RouterLink to="/screener">进入选股器</RouterLink>
        </div>

        <div v-if="searchStore.loading" class="state-card">
          <strong>股票搜索中</strong>
          <p>正在同步匹配股票及其最新评分。</p>
        </div>
        <div v-else-if="searchStore.error" class="state-card state-card--error">
          <strong>股票搜索失败</strong>
          <p>{{ searchStore.error }}</p>
          <button class="btn btn-primary" type="button" @click="runSearch">重试</button>
        </div>
        <div v-else-if="relatedStocks.length" class="stock-result-grid">
          <RouterLink
            v-for="stock in relatedStocks"
            :key="stock.code"
            :to="`/stock/${stock.code}`"
            class="stock-result card"
          >
            <div>
              <h3>{{ stock.name }}</h3>
              <p>{{ stock.symbol || formatStockSymbol(stock.code) }} · {{ stock.industry || '--' }}</p>
            </div>
            <span class="tag tag-success">匹配度 {{ stock.score ?? stock.factorScore ?? '--' }}</span>
            <strong>{{ formatPrice(stock.price) }}</strong>
            <em :class="trendClass(stock.change)">
              {{ formatChange(stock.change) }}
            </em>
            <MiniSparkline :color="trendColor(stock.change)" />
          </RouterLink>
        </div>
        <div v-else class="state-card">
          <strong>暂无匹配股票</strong>
          <p>可以调整行业、市场或时间范围后再试一次。</p>
        </div>
      </section>

      <section v-if="showViewpointSection" class="section-block">
        <div class="block-head">
          <h2>相关观点</h2>
          <span>{{ viewpointTotal }} 条</span>
        </div>

        <div v-if="viewpointLoading" class="state-card">
          <strong>观点搜索中</strong>
          <p>正在聚合股票观点、资讯和已保存研报快照。</p>
        </div>
        <div v-else-if="viewpointResults.length" class="viewpoint-grid">
          <RouterLink
            v-for="item in viewpointResults"
            :key="item.id"
            :to="item.to || '/search'"
            class="viewpoint-card card"
          >
            <div class="viewpoint-card__meta">
              <span class="tag">{{ item.tag || '观点' }}</span>
              <span>{{ formatReportTime(item.publishedAt) }}</span>
            </div>
            <h3>{{ item.title }}</h3>
            <p>{{ item.summary }}</p>
            <footer>
              <strong>{{ item.source || 'Search' }}</strong>
              <span>{{ item.stockCode || 'THEME' }}</span>
            </footer>
          </RouterLink>
        </div>
        <div v-else class="state-card">
          <strong>暂无相关观点</strong>
          <p>当前关键词下还没有命中的观点、资讯或研报快照。</p>
        </div>

        <button
          v-if="viewpointHasMore"
          class="btn btn-ghost load-more"
          type="button"
          :disabled="viewpointLoading"
          @click="loadMoreViewpoints"
        >
          加载更多观点
        </button>
      </section>

      <section v-if="showReportSection" class="section-block">
        <div class="block-head">
          <h2>已保存研报</h2>
          <RouterLink to="/reports">进入研报中心</RouterLink>
        </div>

        <div v-if="reportLoading" class="state-card">
          <strong>研报搜索中</strong>
          <p>正在检索你已保存的研报快照。</p>
        </div>
        <div v-else-if="!userStore.isLoggedIn" class="state-card">
          <strong>登录后可搜索研报</strong>
          <p>当前只会展示你已保存的研报快照，登录后即可按关键字和时间范围检索。</p>
          <RouterLink class="btn btn-muted" to="/reports">前往研报中心</RouterLink>
        </div>
        <div v-else-if="reportResults.length" class="report-list">
          <RouterLink
            v-for="report in reportResults"
            :key="report.id"
            :to="reportLink(report)"
            class="report-line card"
          >
            <time>{{ formatReportTime(report.createTime) }}</time>
            <div>
              <div class="report-line__meta">
                <span class="tag">我的研报</span>
                <span>{{ report.stockName || report.stockCode || '未命名标的' }}</span>
                <span>{{ report.year || '--' }} 年</span>
              </div>
              <h3>{{ getReportTitle(report) }}</h3>
              <p>{{ report.summary || '暂无摘要' }}</p>
            </div>
          </RouterLink>
        </div>
        <div v-else class="state-card">
          <strong>暂无关联研报</strong>
          <p>当前关键词下没有命中已保存的研报快照。</p>
        </div>

        <button
          v-if="reportHasMore"
          class="btn btn-ghost load-more"
          type="button"
          :disabled="reportLoading"
          @click="loadMoreReports"
        >
          加载更多研报
        </button>
      </section>

      <button v-if="hasMoreStocks" class="btn btn-ghost load-more" type="button" @click="loadMoreStocks">
        加载更多股票结果
      </button>
    </section>
  </main>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import MiniSparkline from '@/components/MiniSparkline.vue'
import { getResearchReports } from '@/api/research.js'
import { getSearchViewpoints } from '@/api/search.js'
import { useSearchStore } from '@/stores/search.js'
import { useUserStore } from '@/stores/user.js'
import { formatDateTime, formatStockSymbol } from '@/utils/format.js'

const STOCK_PAGE_SIZE = 4
const VIEWPOINT_PAGE_SIZE = 4
const REPORT_PAGE_SIZE = 5

const route = useRoute()
const searchStore = useSearchStore()
const userStore = useUserStore()

const industries = ['半导体与设备', '软件与服务', '互联网零售']
const selectedIndustries = ref([])
const marketOnly = ref(true)
const dateRange = ref(30)
const activeTab = ref('all')
const visibleStockCount = ref(STOCK_PAGE_SIZE)
const reportResults = ref([])
const reportTotal = ref(0)
const reportLoading = ref(false)
const viewpointResults = ref([])
const viewpointTotal = ref(0)
const viewpointLoading = ref(false)
const reportPage = ref(1)
const viewpointPage = ref(1)

let activeReportRequestId = 0
let activeViewpointRequestId = 0

const keyword = computed(() => String(route.query.q || route.query.keyword || '人工智能'))
const selectedIndustry = computed(() => {
  return selectedIndustries.value.length === 1 ? selectedIndustries.value[0] : undefined
})
const selectedMarket = computed(() => (marketOnly.value ? 'a-share' : undefined))
const stockTotal = computed(() => searchStore.total || searchStore.results.length)
const totalCount = computed(() => stockTotal.value + reportTotal.value + viewpointTotal.value)
const showStockSection = computed(() => activeTab.value === 'all' || activeTab.value === 'stocks')
const showViewpointSection = computed(() => activeTab.value === 'all' || activeTab.value === 'viewpoints')
const showReportSection = computed(() => activeTab.value === 'all' || activeTab.value === 'reports')
const resultTabs = computed(() => [
  { key: 'all', label: `全部 (${totalCount.value})` },
  { key: 'stocks', label: `股票 (${stockTotal.value})` },
  { key: 'viewpoints', label: `观点 (${viewpointTotal.value})` },
  { key: 'reports', label: `研报 (${reportTotal.value})` }
])
const relatedStocks = computed(() => searchStore.results)
const hasMoreStocks = computed(() => showStockSection.value && relatedStocks.value.length < stockTotal.value)
const viewpointHasMore = computed(() => viewpointResults.value.length < viewpointTotal.value)
const reportHasMore = computed(() => reportResults.value.length < reportTotal.value)

function resetReportResults(cancelPending = false) {
  if (cancelPending) {
    activeReportRequestId += 1
  }

  reportResults.value = []
  reportTotal.value = 0
  reportPage.value = 1
  reportLoading.value = false
}

function resetViewpointResults(cancelPending = false) {
  if (cancelPending) {
    activeViewpointRequestId += 1
  }

  viewpointResults.value = []
  viewpointTotal.value = 0
  viewpointPage.value = 1
  viewpointLoading.value = false
}

async function fetchReportResults(
  searchKeyword = keyword.value,
  { page = 1, append = false } = {}
) {
  const normalizedKeyword = String(searchKeyword || '').trim()
  if (!userStore.isLoggedIn || !normalizedKeyword) {
    resetReportResults(true)
    return []
  }

  const requestId = activeReportRequestId + 1
  activeReportRequestId = requestId
  reportLoading.value = true

  try {
    const result = await getResearchReports({
      keyword: normalizedKeyword,
      page,
      size: REPORT_PAGE_SIZE,
      recentDays: dateRange.value
    })

    if (requestId !== activeReportRequestId) {
      return reportResults.value
    }

    const nextRecords = Array.isArray(result?.records) ? result.records : []
    reportResults.value = append ? [...reportResults.value, ...nextRecords] : nextRecords
    reportTotal.value = Number(result?.total || 0)
    reportPage.value = Number(result?.page || page)
    return reportResults.value
  } catch {
    if (requestId !== activeReportRequestId) {
      return reportResults.value
    }

    reportResults.value = []
    reportTotal.value = 0
    reportPage.value = 1
    return []
  } finally {
    if (requestId === activeReportRequestId) {
      reportLoading.value = false
    }
  }
}

async function fetchViewpointResults(
  searchKeyword = keyword.value,
  { page = 1, append = false } = {}
) {
  const normalizedKeyword = String(searchKeyword || '').trim()
  if (!normalizedKeyword) {
    resetViewpointResults(true)
    return []
  }

  const requestId = activeViewpointRequestId + 1
  activeViewpointRequestId = requestId
  viewpointLoading.value = true

  try {
    const result = await getSearchViewpoints({
      keyword: normalizedKeyword,
      industry: selectedIndustry.value,
      market: selectedMarket.value,
      recentDays: dateRange.value,
      page,
      size: VIEWPOINT_PAGE_SIZE
    })

    if (requestId !== activeViewpointRequestId) {
      return viewpointResults.value
    }

    const nextRecords = Array.isArray(result?.records) ? result.records : []
    viewpointResults.value = append ? [...viewpointResults.value, ...nextRecords] : nextRecords
    viewpointTotal.value = Number(result?.total || 0)
    viewpointPage.value = Number(result?.page || page)
    return viewpointResults.value
  } catch {
    if (requestId !== activeViewpointRequestId) {
      return viewpointResults.value
    }

    viewpointResults.value = []
    viewpointTotal.value = 0
    viewpointPage.value = 1
    return []
  } finally {
    if (requestId === activeViewpointRequestId) {
      viewpointLoading.value = false
    }
  }
}

function runSearch() {
  const normalizedKeyword = String(keyword.value || '').trim()

  if (normalizedKeyword) {
    searchStore
      .search({
        keyword: normalizedKeyword,
        industry: selectedIndustry.value,
        market: selectedMarket.value,
        page: 1,
        size: visibleStockCount.value
      })
      .catch(() => {})
  } else {
    searchStore.reset()
  }

  resetReportResults(true)
  resetViewpointResults(true)
  fetchReportResults(normalizedKeyword, { page: 1 }).catch(() => {})
  fetchViewpointResults(normalizedKeyword, { page: 1 }).catch(() => {})
}

function loadMoreStocks() {
  visibleStockCount.value += STOCK_PAGE_SIZE
  runSearch()
}

function loadMoreViewpoints() {
  fetchViewpointResults(keyword.value, {
    page: viewpointPage.value + 1,
    append: true
  }).catch(() => {})
}

function loadMoreReports() {
  fetchReportResults(keyword.value, {
    page: reportPage.value + 1,
    append: true
  }).catch(() => {})
}

function formatChange(value) {
  const amount = Number(value)
  if (!Number.isFinite(amount)) {
    return '--'
  }

  return `${amount >= 0 ? '+' : ''}${amount.toFixed(2)}%`
}

function formatPrice(value) {
  const amount = Number(value)
  if (!Number.isFinite(amount)) {
    return '--'
  }

  return amount.toFixed(2)
}

function trendClass(value) {
  const amount = Number(value)
  return Number.isFinite(amount) && amount < 0 ? 'text-danger' : 'text-success'
}

function trendColor(value) {
  return trendClass(value) === 'text-danger' ? '#b51822' : '#2f9d62'
}

function getReportTitle(report) {
  const stockName = report?.stockName || report?.stockCode || '未命名标的'
  const stockCode = report?.stockCode ? `（${report.stockCode}）` : ''
  const year = report?.year ? `${report.year} 年` : ''
  return `${stockName}${stockCode}${year}研究报告`
}

function reportLink(report) {
  return report?.id ? `/reports?id=${report.id}` : '/reports'
}

function formatReportTime(value) {
  return formatDateTime(value) || '--'
}

watch(keyword, () => {
  visibleStockCount.value = STOCK_PAGE_SIZE
  runSearch()
})

watch(
  [selectedIndustries, marketOnly, dateRange],
  () => {
    visibleStockCount.value = STOCK_PAGE_SIZE
    runSearch()
  },
  { deep: true }
)

watch(
  () => userStore.isLoggedIn,
  () => {
    fetchReportResults(keyword.value, { page: 1 }).catch(() => {})
  }
)

onMounted(runSearch)
</script>

<style scoped>
.search-view {
  gap: 28px;
}

.filter-sidebar {
  position: sticky;
  top: calc(var(--header-height) + 28px);
  display: grid;
  gap: 28px;
  align-content: start;
}

.filter-sidebar h2,
.filter-sidebar h3 {
  margin: 0;
}

.filter-sidebar h3 {
  font-size: 15px;
}

.sidebar-check {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 10px;
  color: var(--color-text-secondary);
}

.pro-card {
  padding: 18px;
  border-radius: 16px;
  background: #eef2f6;
}

.pro-card p {
  margin: 8px 0 0;
  color: var(--color-text-secondary);
  line-height: 1.7;
}

.search-head {
  margin-bottom: 24px;
}

.search-head h1 {
  margin: 0 0 8px;
  font-size: 32px;
}

.search-head p {
  margin: 0;
  color: var(--color-text-secondary);
}

.tabs {
  display: flex;
  gap: 24px;
  margin-bottom: 28px;
  border-bottom: 1px solid var(--color-border);
}

.tabs button {
  border: 0;
  padding: 0 0 14px;
  background: transparent;
  color: var(--color-text-secondary);
  font-weight: 700;
}

.tabs .active {
  color: var(--color-primary);
  border-bottom: 2px solid var(--color-primary);
}

.section-block + .section-block,
.section-block + .load-more,
section + .section-block {
  margin-top: 28px;
}

.block-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 18px;
}

.stock-result-grid,
.viewpoint-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.stock-result,
.viewpoint-card {
  display: grid;
  gap: 14px;
  padding: 22px;
}

.stock-result {
  grid-template-columns: 1fr auto;
  align-items: center;
}

.stock-result h3,
.viewpoint-card h3,
.report-line h3 {
  margin: 0;
}

.stock-result p,
.viewpoint-card p,
.report-line p {
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.6;
}

.stock-result strong {
  font-size: 24px;
}

.stock-result em {
  font-style: normal;
}

.viewpoint-card__meta,
.viewpoint-card footer,
.report-line__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.report-list {
  display: grid;
  gap: 16px;
}

.report-line {
  display: grid;
  grid-template-columns: 120px 1fr;
  gap: 18px;
  padding: 20px;
}

.report-line time {
  color: var(--color-text-secondary);
}

.state-card {
  display: grid;
  gap: 12px;
  padding: 28px;
  border: 1px dashed var(--color-border);
  border-radius: 18px;
  background: #f7f9fb;
  color: var(--color-text-secondary);
}

.state-card strong {
  color: var(--color-text-primary);
}

.state-card--error {
  border-color: rgba(181, 24, 34, 0.28);
  background: #fff8f8;
}

.load-more {
  width: 100%;
  margin-top: 24px;
}

@media (max-width: 960px) {
  .filter-sidebar {
    position: static;
  }

  .stock-result-grid,
  .viewpoint-grid,
  .report-line {
    grid-template-columns: 1fr;
  }
}
</style>
