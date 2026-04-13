<template>
  <div class="page-container page-shell home-view">
    <section class="page-hero hero">
      <div class="page-hero__content hero-copy">
        <span class="pill-badge">财报分析 · 公司对比 · 报告中心 · 系统状态</span>
        <h1>把项目升级成更像投研工作台的界面，用一条完整研究链路读懂公司财报。</h1>
        <p>
          输入股票代码或公司名称，查看单股财务趋势、智能选股、双股对比、结构化研究报告，并把值得跟踪的公司收进观察池。
        </p>

        <div class="info-strip">
          <span class="info-chip"><strong>{{ visibleHotStocks.length }}</strong> 只首页展示股票</span>
          <span class="info-chip"><strong>A 股 6 位代码</strong> 统一研究入口</span>
          <span class="info-chip"><strong>筛选 / 详情 / 报告 / 系统</strong> 一条研究链路</span>
        </div>

        <form class="hero-search" @submit.prevent="handleSearch">
          <input
            v-model="searchCode"
            class="surface-input"
            type="text"
            placeholder="输入股票代码或关键词，例如 600519、贵州茅台"
          />
          <button class="primary-btn hero-btn" type="submit">开始分析</button>
        </form>

        <div class="hero-actions">
          <button class="ghost-btn" type="button" @click="router.push('/screener')">进入智能选股</button>
          <button class="ghost-btn" type="button" @click="router.push('/compare')">进入双股对比</button>
          <button class="soft-btn" type="button" @click="quickOpen('600519')">查看示例股票</button>
        </div>
      </div>

      <div class="page-hero__aside hero-spotlight">
        <div class="spotlight-card">
          <small>当前首页数据池</small>
          <strong>{{ stockStore.hotStocks.length || 0 }} 只股票已接入展示</strong>
          <p>
            首页股票来自后端同步后的真实基础股票表，优先展示观察池和高关注公司的最新行情与概况。
          </p>
        </div>
        <div class="feature-grid">
          <article class="feature-card">
            <span>智能选股</span>
            <strong>行业 + ROE + 增速 + 杠杆组合筛选</strong>
          </article>
          <article class="feature-card">
            <span>结构化报告</span>
            <strong>一键生成、保存快照、导出 Markdown / HTML</strong>
          </article>
          <article class="feature-card">
            <span>系统状态</span>
            <strong>同步任务状态、失败原因和统计摘要可视化</strong>
          </article>
        </div>
      </div>
    </section>

    <section class="market-overview card">
      <div class="section-header">
        <div>
          <h2 class="section-title">市场观察池</h2>
          <p class="section-subtitle">从真实股票基础表中优先展示常见研究标的，帮助你快速开始分析。</p>
        </div>
        <span class="pill-badge">优先展示前 8 只</span>
      </div>

      <div v-if="stockStore.hotStocksLoading" class="status-block">正在加载市场观察池...</div>
      <div v-else-if="stockStore.hotStocksError" class="status-block error">{{ stockStore.hotStocksError }}</div>
      <div v-else-if="stockStore.hotStocks.length" class="market-grid">
        <StockCard
          v-for="stock in visibleHotStocks"
          :key="stock.code"
          :name="stock.name"
          :code="stock.code"
          :change="stock.change"
          @click="handleCardClick(stock.code)"
        />
      </div>
      <div v-else class="empty-state-card">
        <strong>市场观察池暂时还是空的</strong>
        <p>后端同步完成后，这里会优先展示适合快速研究的股票入口。</p>
      </div>
    </section>

    <section class="capabilities-grid">
      <article class="card capability-card">
        <span class="capability-index">01</span>
        <h3>真实数据链路</h3>
        <p>基础信息、行情和财报都来自后端同步落库结果，首页、详情和对比页共用同一套数据口径。</p>
      </article>
      <article class="card capability-card">
        <span class="capability-index">02</span>
        <h3>研究工作台</h3>
        <p>从智能选股到个股详情、双股对比、报告中心，形成完整的毕业级研究闭环。</p>
      </article>
      <article class="card capability-card">
        <span class="capability-index">03</span>
        <h3>系统稳定性</h3>
        <p>同步任务状态、失败原因、最近日志和交付能力都能直接展示，适合答辩与作品集说明。</p>
      </article>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import StockCard from '@/components/StockCard.vue'
import { useStockStore } from '@/stores/stock.js'

const router = useRouter()
const stockStore = useStockStore()
const searchCode = ref('')
const exactCodePattern = /^[0-9]{6}$/
const visibleHotStocks = computed(() => stockStore.hotStocks.slice(0, 8))

function handleSearch() {
  const keyword = searchCode.value.trim()
  if (!keyword) {
    return
  }

  if (exactCodePattern.test(keyword)) {
    router.push(`/stock/${keyword}`)
    return
  }

  router.push(`/search?q=${encodeURIComponent(keyword)}`)
}

function handleCardClick(code) {
  router.push(`/stock/${code}`)
}

function quickOpen(code) {
  router.push(`/stock/${code}`)
}

onMounted(() => {
  stockStore.fetchHotStocks().catch(() => {})
})
</script>

<style scoped>
.home-view {
  gap: 26px;
}

.hero-search {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 12px;
  margin-top: 28px;
}

.hero-btn {
  min-width: 132px;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
}

.spotlight-card {
  padding: 24px;
  border-radius: 24px;
  background: linear-gradient(160deg, #10213d, #2457f5);
  color: #fff;
  box-shadow: 0 20px 42px rgba(16, 33, 61, 0.28);
}

.spotlight-card small {
  opacity: 0.72;
}

.spotlight-card strong {
  display: block;
  margin: 10px 0 12px;
  font-size: 1.55rem;
  line-height: 1.2;
}

.spotlight-card p {
  color: rgba(248, 250, 252, 0.88);
}

.market-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.capabilities-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.capability-card {
  min-height: 190px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.capability-index {
  color: var(--color-primary);
  font-size: 0.82rem;
  font-weight: 800;
  letter-spacing: 0.08em;
}

.capability-card h3 {
  font-size: 1.3rem;
}

.capability-card p {
  color: var(--color-text-secondary);
  max-width: 32ch;
}

@media (max-width: 1024px) {
  .market-grid,
  .capabilities-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .hero-search,
  .market-grid,
  .capabilities-grid {
    grid-template-columns: 1fr;
  }
}
</style>
