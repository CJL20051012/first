<template>
  <div class="page-container page-shell search-results-view">
    <section class="page-hero result-header">
      <div class="page-hero__content">
        <span class="pill-badge">市场搜索</span>
        <h1>搜索结果</h1>
        <p v-if="store.keyword">
          关键词“{{ store.keyword }}”共匹配 {{ store.results.length }} 条结果，可直接进入详情页继续分析。
        </p>
        <p v-else>输入股票代码或公司名称，快速定位你要研究的公司。</p>
        <div class="info-strip">
          <span class="info-chip"><strong>{{ store.results.length }}</strong> 条匹配结果</span>
          <span class="info-chip">
            <strong>{{ store.lastSource === 'api' ? '真实接口' : '待查询' }}</strong> 当前搜索来源
          </span>
        </div>
      </div>

      <div class="page-hero__aside">
        <article class="feature-card">
          <span>真正防抖</span>
          <strong>在页面里直接继续输入，系统会自动延迟请求，避免重复打接口</strong>
        </article>
        <article class="feature-card">
          <span>快速跳转</span>
          <strong>搜索结果支持一键进入个股工作台</strong>
        </article>
      </div>
    </section>

    <section class="card search-toolbar">
      <label class="toolbar-field">
        <span>继续检索</span>
        <input
          v-model="searchInput"
          class="surface-input"
          type="text"
          placeholder="输入股票代码、简称或公司全称"
        />
      </label>
      <p class="toolbar-tip">输入后会自动防抖搜索；输入 6 位代码也会保留在结果页里方便横向查看。</p>
    </section>

    <section class="card">
      <div v-if="store.loading" class="status-block">搜索中...</div>
      <div v-else-if="store.error" class="status-block error">{{ store.error }}</div>
      <div v-else-if="store.results.length" class="results-list">
        <article v-for="item in store.results" :key="item.code" class="result-item interactive-card">
          <div class="result-main">
            <div>
              <strong>{{ item.name }}</strong>
              <span>{{ formatStockSymbol(item.code) }}</span>
            </div>
            <div class="result-side">
              <span class="pill-badge">{{ item.industry || 'A 股上市公司' }}</span>
              <span class="result-change" :class="item.change >= 0 ? 'trend-up' : 'trend-down'">
                {{ item.change >= 0 ? '+' : '' }}{{ Number(item.change || 0).toFixed(2) }}%
              </span>
            </div>
          </div>
          <button class="ghost-btn" type="button" @click="goToDetail(item.code)">查看详情</button>
        </article>
      </div>
      <div v-else class="empty-state-card">
        <strong>{{ store.keyword ? '没有找到匹配公司' : '等待你的第一次搜索' }}</strong>
        <p v-if="store.keyword">可以尝试换一个股票代码、简称或公司全称再次搜索。</p>
        <p v-else>输入股票代码或公司名称，系统会帮你快速定位研究对象。</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSearchStore } from '@/stores/search.js'
import { formatStockSymbol } from '@/utils/format.js'

const route = useRoute()
const router = useRouter()
const store = useSearchStore()
const searchInput = ref('')

function syncQuery(keyword) {
  const trimmed = keyword.trim()
  const target = {
    path: '/search',
    query: trimmed ? { q: trimmed } : {}
  }

  if (typeof router.replace === 'function') {
    router.replace(target)
    return
  }

  if (typeof router.push === 'function') {
    router.push(target)
  }
}

async function performSearch(keyword, useDebounce = true) {
  try {
    if (useDebounce) {
      await store.searchDebounced(keyword)
      return
    }

    await store.search(keyword)
  } catch {
    // Store keeps error state.
  }
}

function goToDetail(code) {
  router.push(`/stock/${code}`)
}

watch(
  () => route.query.q,
  (query) => {
    const keyword = String(query || '')
    if (keyword !== searchInput.value) {
      searchInput.value = keyword
    }
    if (keyword !== store.keyword) {
      performSearch(keyword)
    }
  }
)

watch(searchInput, (value) => {
  syncQuery(value)
  performSearch(value)
})

onMounted(() => {
  const keyword = String(route.query.q || route.query.keyword || '')
  searchInput.value = keyword
  performSearch(keyword, false)
})
</script>

<style scoped>
.search-results-view {
  gap: 20px;
}

.search-toolbar {
  display: grid;
  gap: 10px;
}

.toolbar-field {
  display: grid;
  gap: 8px;
}

.toolbar-field span {
  color: var(--color-text-secondary);
  font-size: 0.9rem;
  font-weight: 700;
}

.toolbar-tip {
  color: var(--color-text-secondary);
  font-size: 0.9rem;
}

.search-results-view :deep(.empty-state-card) {
  min-height: 160px;
  display: grid;
  place-items: center;
  align-content: center;
}

.search-results-view :deep(.empty-state-card p) {
  max-width: 460px;
  margin: 0 auto;
}

.results-list {
  display: grid;
  gap: 14px;
}

.result-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px;
  border: 1px solid var(--color-border-light);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.74);
}

.result-main,
.result-side {
  display: flex;
  align-items: center;
  gap: 16px;
}

.result-main strong,
.result-main span {
  display: block;
}

.result-main span {
  color: var(--color-text-secondary);
  font-size: 0.9rem;
}

.result-side {
  margin-left: auto;
}

.result-change {
  min-width: 82px;
  font-size: 1rem;
  font-weight: 800;
  text-align: right;
}

@media (max-width: 768px) {
  .result-item,
  .result-main,
  .result-side {
    flex-direction: column;
    align-items: flex-start;
  }

  .result-side {
    margin-left: 0;
  }
}
</style>
