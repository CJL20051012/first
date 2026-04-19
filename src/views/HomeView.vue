<template>
  <main class="home-view">
    <section class="market-strip" aria-label="市场指数">
      <div v-for="tick in marketTicks" :key="tick.label" class="market-strip__item">
        <span>{{ tick.label }}</span>
        <strong>{{ tick.value }}</strong>
        <em :class="tick.positive ? 'text-success' : 'text-danger'">{{ tick.change }}</em>
      </div>
    </section>

    <div class="page page--wide home-grid">
      <section class="hero card">
        <div class="hero__pattern" aria-hidden="true"></div>
        <div class="hero__content">
          <h1>挖掘财务数据背后的真实价值</h1>
          <p>利用 AI 驱动的智能分析，重塑您的投资研究流。</p>
          <form class="hero-search" @submit.prevent="goSearch">
            <span>⌕</span>
            <input v-model.trim="keyword" placeholder="输入股票代码或名称，如：600519 贵州茅台" />
            <button class="btn btn-ghost" type="submit">智能搜索</button>
          </form>
          <div class="daily-focus">
            <strong>DAILY FOCUS</strong>
            <span>同步真实 A 股基础面</span>
            <span>生成结构化研报快照</span>
            <span>跟踪自选股财务变化</span>
          </div>
        </div>
      </section>

      <aside class="right-rail">
        <section class="card card-pad watch-card">
          <div class="panel-title">
            <h2 class="section-title">自选股实时行情</h2>
            <span>•••</span>
          </div>
          <template v-if="watchList.length">
            <RouterLink v-for="stock in watchList" :key="stock.code" :to="`/stock/${stock.code}`" class="watch-row">
              <span>
                <strong>{{ stock.name }}</strong>
                <small>{{ stock.symbol }}</small>
              </span>
              <span :class="stock.change == null || stock.change >= 0 ? 'text-success' : 'text-danger'">
                <strong>{{ stock.price }}</strong>
                <small>{{ formatChange(stock.change) }}</small>
              </span>
            </RouterLink>
          </template>
          <div v-else class="empty-card">
            <strong>暂无行情数据</strong>
            <p>后端热门股票接口返回后会展示真实行情。</p>
          </div>
          <RouterLink class="btn btn-ghost watch-action" to="/user">管理自选列表</RouterLink>
        </section>

        <section class="member-card">
          <strong>高级分析师</strong>
          <p>解锁 500+ A 股公司核心财务数据透视</p>
          <RouterLink class="btn" to="/user">立即升级会员</RouterLink>
        </section>

        <section class="news-list">
          <h2 class="section-title">财经快讯</h2>
          <template v-if="newsItems.length">
            <article v-for="item in newsItems" :key="item.id || `${item.time}-${item.title}`">
              <time>{{ item.time }}</time>
              <p>{{ item.text }}</p>
            </article>
          </template>
          <div v-else class="empty-card">
            <strong>暂无财经快讯</strong>
            <p>当前未接入新闻接口，不展示静态新闻。</p>
          </div>
        </section>
      </aside>

      <section class="shortcut-grid">
        <RouterLink class="shortcut-card card" to="/screener">
          <span>◱</span>
          <strong>智能选股器</strong>
          <small>150+ 因子模型</small>
        </RouterLink>
        <RouterLink class="shortcut-card card" to="/compare">
          <span>↔</span>
          <strong>财务对比</strong>
          <small>多维数据透视</small>
        </RouterLink>
        <RouterLink class="shortcut-card card" to="/reports">
          <span>◫</span>
          <strong>研报中心</strong>
          <small>机构核心观点</small>
        </RouterLink>
        <RouterLink class="shortcut-card card" to="/search?q=人工智能">
          <span>蠠</span>
          <strong>AI 智库</strong>
          <small>秒级深度解析</small>
        </RouterLink>
      </section>

      <section class="reports-section">
        <div class="panel-title">
          <h2 class="section-title">精选深度研报</h2>
          <RouterLink class="muted" to="/reports">查看更多报告</RouterLink>
        </div>
        <div v-if="featuredReports.length" class="featured-reports">
          <article v-for="report in featuredReports" :key="report.title" class="report-card card">
            <div :class="`report-visual--${report.accent}`" class="report-visual"></div>
            <div class="report-meta">
              <span class="tag">{{ report.tag }}</span>
              <time>{{ report.date }}</time>
            </div>
            <h3>{{ report.title }}</h3>
            <p>{{ report.summary }}</p>
          </article>
        </div>
        <div v-else class="empty-card empty-card--wide">
          <strong>暂无精选研报</strong>
          <p>保存真实研报快照后，这里会优先展示报告中心数据。</p>
        </div>
      </section>

      <section class="bottom-grid">
        <article class="card card-pad ai-feed">
          <h2 class="section-title">AI 秒速情报追踪</h2>
          <template v-if="aiSignals.length">
            <div v-for="signal in aiSignals" :key="signal.time" class="signal-row">
              <time>{{ signal.time }}</time>
              <p>{{ signal.text }}</p>
            </div>
          </template>
          <div v-else class="empty-card">
            <strong>暂无 AI 情报</strong>
            <p>AI 情报流接口接入后会展示真实追踪结果。</p>
          </div>
        </article>

        <article class="card card-pad board-card">
          <h2 class="section-title">今日热门板块</h2>
          <template v-if="boardHotList.length">
            <div v-for="board in boardHotList" :key="board.name" class="board-row">
              <span>
                <strong>{{ board.name }}</strong>
                <small>{{ board.meta }}</small>
              </span>
              <em :class="board.change >= 0 ? 'text-success' : 'text-danger'">
                {{ board.change >= 0 ? '+' : '' }}{{ board.change }}%
              </em>
            </div>
          </template>
          <div v-else class="empty-card">
            <strong>暂无板块热度</strong>
            <p>当前后端未提供板块行情接口。</p>
          </div>
        </article>
      </section>
    </div>
  </main>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fallbackFinancialNews, getFinancialNews } from '@/api/news.js'
import { useResearchReportStore } from '@/stores/research-report.js'
import { useStockStore } from '@/stores/stock.js'
import { formatDate, formatStockSymbol } from '@/utils/format.js'

const router = useRouter()
const reportStore = useResearchReportStore()
const stockStore = useStockStore()
const keyword = ref('')
const financialNews = ref(fallbackFinancialNews.slice(0, 3))

const marketTicks = computed(() => [
  { label: '上证指数', value: '待接入', change: '--', positive: true },
  { label: '深证成指', value: '待接入', change: '--', positive: true },
  { label: '创业板指', value: '待接入', change: '--', positive: true }
])

const newsItems = computed(() =>
  financialNews.value.map((item) => ({
    id: item.id,
    title: item.title,
    time: formatNewsTime(item.publishTime),
    text: item.summary || item.title
  }))
)

const aiSignals = computed(() => [])
const boardHotList = computed(() => [])

const watchList = computed(() =>
  stockStore.hotStocks.slice(0, 3).map((stock) => ({
    ...stock,
    symbol: stock.symbol || formatStockSymbol(stock.code),
    price: stock.price ?? '--',
    change: Number.isFinite(Number(stock.change)) ? Number(stock.change) : null
  }))
)

const featuredReports = computed(() => {
  const realReports = reportStore.reports.slice(0, 2).map((report) => ({
    tag: `${report.year || ''} 研究快照`.trim(),
    date: formatDate(report.createTime) || String(report.year || ''),
    title: `${report.stockName || report.stockCode || '个股'}：${report.summary || '研究报告'}`,
    summary: report.reportMarkdown || report.summary || '后端报告中心返回的研究快照。',
    accent: 'vessel'
  }))

  return realReports
})

function formatChange(value) {
  if (value == null) {
    return '--'
  }

  return `${value >= 0 ? '+' : ''}${value}%`
}

function formatNewsTime(value) {
  const text = String(value || '').trim()
  if (!text) {
    return '--:--'
  }
  if (text.length >= 16) {
    return text.slice(11, 16)
  }
  return text
}

async function loadFinancialNews() {
  try {
    const pageResult = await getFinancialNews({ page: 1, size: 3 })
    financialNews.value =
      Array.isArray(pageResult?.records) && pageResult.records.length > 0
        ? pageResult.records
        : fallbackFinancialNews.slice(0, 3)
  } catch {
    financialNews.value = fallbackFinancialNews.slice(0, 3)
  }
}

function goSearch() {
  if (keyword.value) {
    router.push({ path: '/search', query: { q: keyword.value } })
  }
}

onMounted(() => {
  stockStore.fetchHotStocks().catch(() => {})
  loadFinancialNews()
  if (import.meta.env.MODE !== 'test') {
    reportStore.fetchReports({ page: 1, size: 2 }).catch(() => {})
  }
})
</script>

<style scoped>
.home-view {
  background: var(--color-surface);
}

.market-strip {
  height: 34px;
  display: flex;
  gap: 48px;
  align-items: center;
  overflow: hidden;
  padding: 0 32px;
  border-bottom: 1px solid var(--color-border-light);
  background: #fff;
  white-space: nowrap;
}

.market-strip__item {
  display: flex;
  gap: 10px;
  align-items: center;
  font-size: 12px;
}

.market-strip span {
  color: var(--color-text-secondary);
  font-weight: 800;
  letter-spacing: 0.08em;
}

.market-strip strong,
.market-strip em {
  font-style: normal;
  font-weight: 800;
}

.home-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 30px;
}

.hero {
  position: relative;
  min-height: 330px;
  overflow: hidden;
  background: #1f78bd;
  color: #fff;
  grid-column: 1;
}

.hero__pattern {
  position: absolute;
  inset: 0;
  opacity: 0.12;
  background:
    radial-gradient(circle at 92% 42%, transparent 0 38px, #fff 40px 72px, transparent 74px),
    linear-gradient(130deg, transparent 64%, #fff 65% 68%, transparent 69%),
    linear-gradient(125deg, transparent 70%, #fff 71% 74%, transparent 75%);
}

.hero__content {
  position: relative;
  z-index: 1;
  padding: 52px;
}

.hero h1 {
  margin: 0 0 16px;
  font-size: clamp(30px, 4vw, 42px);
  font-weight: 500;
}

.hero p {
  margin: 0 0 38px;
  color: rgba(255, 255, 255, 0.82);
  font-size: 18px;
}

.hero-search {
  width: min(100%, 760px);
  min-height: 58px;
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 14px;
  align-items: center;
  padding: 0 8px 0 24px;
  background: rgba(255, 255, 255, 0.13);
}

.hero-search input {
  border: 0;
  outline: 0;
  background: transparent;
  color: #fff;
}

.hero-search input::placeholder {
  color: rgba(255, 255, 255, 0.68);
}

.daily-focus {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin-top: 50px;
  align-items: center;
}

.daily-focus strong,
.daily-focus span {
  padding: 8px 14px;
  background: rgba(255, 255, 255, 0.08);
  font-size: 12px;
}

.right-rail {
  grid-row: span 4;
  display: grid;
  gap: 26px;
}

.watch-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  background: #fff;
  outline: 1px solid rgba(220, 227, 235, 0.15);
}

.watch-row + .watch-row {
  margin-top: 12px;
}

.watch-row span {
  display: grid;
  gap: 3px;
}

.watch-row small {
  color: var(--color-text-secondary);
}

.watch-action {
  width: 100%;
  margin-top: 18px;
}

.empty-card {
  display: grid;
  gap: 8px;
  padding: 18px;
  border: 1px dashed var(--color-border);
  background: #f7f9fb;
  color: var(--color-text-secondary);
}

.empty-card strong {
  color: var(--color-text-primary);
}

.empty-card p {
  margin: 0;
  line-height: 1.6;
}

.empty-card--wide {
  margin-top: 16px;
}

.member-card {
  padding: 32px;
  background: var(--color-primary);
  color: #fff;
}

.member-card strong {
  display: block;
  margin-bottom: 18px;
}

.member-card p {
  font-size: 20px;
  line-height: 1.45;
}

.member-card .btn {
  width: 100%;
  background: #fff;
  color: var(--color-primary);
}

.news-list {
  display: grid;
  gap: 16px;
}

.news-list article {
  border-top: 1px solid var(--color-border);
  padding-top: 14px;
}

.news-list time {
  color: var(--color-text-muted);
  font-size: 12px;
}

.news-list p {
  margin: 6px 0 0;
  line-height: 1.7;
}

.shortcut-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 24px;
}

.shortcut-card {
  min-height: 96px;
  display: grid;
  grid-template-columns: 52px 1fr;
  column-gap: 16px;
  align-items: center;
  padding: 22px 24px;
}

.shortcut-card span {
  grid-row: span 2;
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  background: #e7f0f7;
  color: var(--color-primary);
  font-size: 22px;
}

.shortcut-card strong {
  align-self: end;
  font-size: 16px;
}

.shortcut-card small {
  align-self: start;
  color: var(--color-text-secondary);
}

.reports-section,
.bottom-grid {
  grid-column: 1;
}

.featured-reports {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 28px;
}

.report-card {
  overflow: hidden;
}

.report-visual {
  height: 220px;
  background:
    radial-gradient(circle at 50% 42%, rgba(179, 108, 22, 0.9), transparent 17%),
    radial-gradient(circle at 50% 35%, #172018, #020403 58%);
}

.report-visual--vessel {
  background:
    radial-gradient(circle at 50% 50%, #b16d23, #120d08 26%, #030403 66%),
    linear-gradient(90deg, #030403, #1f2a21);
}

.report-meta,
.report-card h3,
.report-card p {
  margin-left: 0;
  padding-inline: 0;
}

.report-card {
  padding-bottom: 22px;
}

.report-card > :not(.report-visual) {
  margin-inline: 22px;
}

.report-meta {
  margin-top: 18px;
  display: flex;
  justify-content: space-between;
  color: var(--color-text-muted);
}

.report-card h3 {
  margin-top: 14px;
  margin-bottom: 10px;
  font-size: 20px;
  line-height: 1.45;
}

.report-card p {
  color: var(--color-text-secondary);
  line-height: 1.75;
}

.bottom-grid {
  display: grid;
  grid-template-columns: 1.5fr 0.8fr;
  gap: 28px;
}

.signal-row,
.board-row {
  display: grid;
  grid-template-columns: 72px minmax(0, 1fr);
  gap: 18px;
  padding: 15px 0;
  border-bottom: 1px solid var(--color-border-light);
}

.signal-row time {
  color: var(--color-text-secondary);
  font-weight: 800;
}

.signal-row p,
.board-row p {
  margin: 0;
  line-height: 1.7;
}

.board-row {
  grid-template-columns: 1fr auto;
  align-items: center;
}

.board-row span {
  display: grid;
  gap: 4px;
}

.board-row small {
  color: var(--color-text-secondary);
}

.board-row em {
  font-style: normal;
  font-weight: 800;
}

@media (max-width: 1080px) {
  .home-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }

  .right-rail,
  .reports-section,
  .bottom-grid {
    grid-column: auto;
  }

  .shortcut-grid,
  .featured-reports {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .hero__content {
    padding: 30px;
  }

  .hero-search,
  .shortcut-grid,
  .featured-reports {
    grid-template-columns: 1fr;
  }

  .hero-search {
    padding: 16px;
  }
}
</style>
