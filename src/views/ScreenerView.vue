<template>
  <div class="page-container page-shell screener-view">
    <section class="page-hero">
      <div class="page-hero__content">
        <span class="pill-badge">智能选股</span>
        <h1>把行业、质量、成长和关键词放进同一套筛选器里，快速圈定候选公司。</h1>
        <p>支持行业、ROE、资产负债率、营收增速、净利增速与排序字段组合筛选，结果可直接加入观察池。</p>
        <div class="info-strip">
          <span class="info-chip"><strong>{{ screenerStore.total }}</strong> 条筛选结果</span>
          <span class="info-chip"><strong>{{ screenerStore.filters.sortBy }}</strong> 当前排序字段</span>
          <span class="info-chip"><strong>{{ screenerStore.filters.order }}</strong> 排序方向</span>
        </div>
      </div>

      <div class="page-hero__aside">
        <article class="feature-card">
          <span>毕业级展示</span>
          <strong>适合答辩演示“筛选候选池 -> 进入详情 -> 生成报告”的完整研究链路</strong>
        </article>
      </div>
    </section>

    <section class="card filter-panel">
      <div class="filter-grid">
        <label class="filter-field">
          <span>关键词</span>
          <input
            :value="screenerStore.filters.keyword"
            class="surface-input"
            type="text"
            placeholder="如 茅台 / 600519"
            @input="updateField('keyword', $event.target.value)"
          />
        </label>

        <label class="filter-field">
          <span>行业</span>
          <input
            :value="screenerStore.filters.industry"
            class="surface-input"
            type="text"
            placeholder="如 白酒 / 银行"
            @input="updateField('industry', $event.target.value)"
          />
        </label>

        <label class="filter-field">
          <span>最低 ROE</span>
          <input
            :value="screenerStore.filters.minRoe"
            class="surface-input"
            type="number"
            step="0.01"
            placeholder="0.15"
            @input="updateField('minRoe', $event.target.value)"
          />
        </label>

        <label class="filter-field">
          <span>最高资产负债率</span>
          <input
            :value="screenerStore.filters.maxDebtRatio"
            class="surface-input"
            type="number"
            step="0.01"
            placeholder="0.60"
            @input="updateField('maxDebtRatio', $event.target.value)"
          />
        </label>

        <label class="filter-field">
          <span>最低营收同比</span>
          <input
            :value="screenerStore.filters.minYoyRevenue"
            class="surface-input"
            type="number"
            step="0.01"
            placeholder="0.10"
            @input="updateField('minYoyRevenue', $event.target.value)"
          />
        </label>

        <label class="filter-field">
          <span>最低净利同比</span>
          <input
            :value="screenerStore.filters.minYoyNetProfit"
            class="surface-input"
            type="number"
            step="0.01"
            placeholder="0.10"
            @input="updateField('minYoyNetProfit', $event.target.value)"
          />
        </label>

        <label class="filter-field">
          <span>最低综合因子</span>
          <input
            :value="screenerStore.filters.minFactorScore"
            class="surface-input"
            type="number"
            step="1"
            placeholder="65"
            @input="updateField('minFactorScore', $event.target.value)"
          />
        </label>

        <label class="filter-field">
          <span>排序字段</span>
          <select
            class="surface-select"
            :value="screenerStore.filters.sortBy"
            @change="updateField('sortBy', $event.target.value)"
          >
            <option value="factorScore">综合因子</option>
            <option value="profitabilityScore">盈利评分</option>
            <option value="growthScore">成长评分</option>
            <option value="solvencyScore">偿债评分</option>
            <option value="valuationScore">估值评分</option>
            <option value="cashflowScore">现金流评分</option>
            <option value="roe">ROE</option>
            <option value="debtRatio">资产负债率</option>
            <option value="yoyRevenue">营收同比</option>
            <option value="yoyNetProfit">净利同比</option>
            <option value="change">涨跌幅</option>
            <option value="name">名称</option>
            <option value="code">代码</option>
          </select>
        </label>

        <label class="filter-field">
          <span>排序方向</span>
          <select
            class="surface-select"
            :value="screenerStore.filters.order"
            @change="updateField('order', $event.target.value)"
          >
            <option value="desc">降序</option>
            <option value="asc">升序</option>
          </select>
        </label>
      </div>

      <div class="filter-actions">
        <button class="primary-btn" type="button" @click="submitFilters">开始筛选</button>
        <button class="ghost-btn" type="button" @click="resetFilters">重置条件</button>
      </div>
    </section>

    <section class="card">
      <div class="section-header">
        <div>
          <h2 class="section-title">候选结果</h2>
          <p class="section-subtitle">分页展示筛选结果，并支持一键加入观察池或进入详情页。</p>
        </div>
      </div>

      <div v-if="screenerStore.loading" class="status-block">正在筛选候选公司...</div>
      <div v-else-if="screenerStore.error" class="status-block error">{{ screenerStore.error }}</div>
      <div v-else-if="!screenerStore.results.length" class="empty-state-card">
        <strong>{{ screenerStore.loaded ? '当前条件下没有匹配公司' : '等待第一次筛选' }}</strong>
        <p>你可以先只填一个行业或关键词，再逐步叠加财务条件。</p>
      </div>
      <div v-else class="results-grid">
        <article
          v-for="item in screenerStore.results"
          :key="item.code"
          class="result-card interactive-card"
        >
          <div class="result-card__head">
            <div>
              <strong>{{ item.name }}</strong>
              <p>{{ formatStockSymbol(item.code) }}</p>
            </div>
            <span class="pill-badge">{{ item.industry || '未分类行业' }}</span>
          </div>

          <div class="result-metrics">
            <span>综合因子：{{ formatScore(item.factorScore) }}</span>
            <span>ROE：{{ formatPercent(item.roe) || '--' }}</span>
            <span>负债率：{{ formatPercent(item.debtRatio) || '--' }}</span>
            <span>营收同比：{{ formatPercent(item.yoyRevenue) || '--' }}</span>
            <span>净利同比：{{ formatPercent(item.yoyNetProfit) || '--' }}</span>
          </div>

          <div class="factor-panel">
            <strong>{{ item.factorSummary || '暂无因子解释' }}</strong>
            <p>
              盈利 {{ formatScore(item.profitabilityScore) }} · 成长 {{ formatScore(item.growthScore) }}
              · 偿债 {{ formatScore(item.solvencyScore) }} · 现金流 {{ formatScore(item.cashflowScore) }}
            </p>
            <p v-if="item.missingFields?.length">缺失字段：{{ item.missingFields.join('、') }}</p>
          </div>

          <div class="result-actions">
            <button class="ghost-btn" type="button" @click="goToDetail(item.code)">查看详情</button>
            <button class="soft-btn" type="button" @click="handleFavorite(item)">
              {{ isFavorited(item.code) ? '已在观察池' : '加入观察池' }}
            </button>
          </div>
        </article>
      </div>

      <div v-if="screenerStore.total > screenerStore.filters.size" class="pagination-bar">
        <button
          class="ghost-btn"
          type="button"
          :disabled="screenerStore.filters.page <= 1"
          @click="changePage(screenerStore.filters.page - 1)"
        >
          上一页
        </button>
        <span>
          第 {{ screenerStore.filters.page }} / {{ screenerStore.totalPages }} 页，共
          {{ screenerStore.total }} 条
        </span>
        <button
          class="ghost-btn"
          type="button"
          :disabled="screenerStore.filters.page >= screenerStore.totalPages"
          @click="changePage(screenerStore.filters.page + 1)"
        >
          下一页
        </button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useScreenerStore } from '@/stores/screener.js'
import { useUserStore } from '@/stores/user.js'
import { formatPercent, formatStockSymbol } from '@/utils/format.js'
import { notifyInfo, notifySuccess } from '@/utils/notify.js'

const router = useRouter()
const screenerStore = useScreenerStore()
const userStore = useUserStore()

function updateField(key, value) {
  screenerStore.updateFilter(key, value)
}

function submitFilters() {
  screenerStore.setPage(1)
  screenerStore.fetchResults().catch(() => {})
}

function resetFilters() {
  screenerStore.resetFilters()
  screenerStore.fetchResults().catch(() => {})
}

function changePage(page) {
  screenerStore.setPage(page)
  screenerStore.fetchResults().catch(() => {})
}

function goToDetail(code) {
  router.push(`/stock/${code}`)
}

function isFavorited(code) {
  return userStore.favorites.some((item) => item.code === code)
}

function formatScore(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number.toFixed(1) : '--'
}

async function handleFavorite(stock) {
  if (!userStore.isLoggedIn) {
    notifyInfo('请先登录后再加入观察池')
    await router.push('/login')
    return
  }

  if (isFavorited(stock.code)) {
    notifyInfo('该股票已经在观察池中')
    return
  }

  await userStore.addFavorite(stock)
  notifySuccess('已加入观察池')
}

onMounted(async () => {
  if (userStore.isLoggedIn) {
    userStore.fetchFavorites().catch(() => {})
  }

  screenerStore.fetchResults().catch(() => {})
})
</script>

<style scoped>
.screener-view {
  gap: 22px;
}

.filter-panel {
  display: grid;
  gap: 18px;
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.filter-field {
  display: grid;
  gap: 8px;
}

.filter-field span {
  color: var(--color-text-secondary);
  font-size: 0.88rem;
  font-weight: 700;
}

.filter-actions,
.pagination-bar,
.result-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.result-card {
  display: grid;
  gap: 16px;
}

.result-card__head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.result-card__head p {
  color: var(--color-text-secondary);
}

.result-metrics {
  display: grid;
  gap: 8px;
  color: var(--color-text-secondary);
  font-size: 0.92rem;
}

.factor-panel {
  display: grid;
  gap: 6px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.68);
}

.factor-panel strong {
  font-size: 0.92rem;
}

.factor-panel p {
  color: var(--color-text-secondary);
  font-size: 0.86rem;
}

.pagination-bar {
  justify-content: space-between;
  margin-top: 18px;
}

@media (max-width: 1024px) {
  .filter-grid,
  .results-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .filter-grid,
  .results-grid {
    grid-template-columns: 1fr;
  }

  .pagination-bar {
    justify-content: flex-start;
  }
}
</style>
