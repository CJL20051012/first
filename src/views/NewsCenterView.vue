<template>
  <main class="page page--wide news-view">
    <section class="news-shell">
      <header class="news-head">
        <div>
          <p class="news-head__eyebrow">Market News</p>
          <h1>财经快讯中心</h1>
          <p>支持关键词检索、分页浏览和源站跳转，适合做首页快讯的延展查看。</p>
        </div>

        <form class="news-search" @submit.prevent="applyKeyword">
          <input v-model.trim="keywordInput" class="field" type="search" placeholder="输入主题、标题或来源关键词" />
          <button class="btn btn-primary" type="submit">查询</button>
          <button class="btn btn-muted" type="button" @click="resetKeyword">重置</button>
        </form>
      </header>

      <div class="news-summary card card-pad">
        <strong>{{ pagination.total }}</strong>
        <span>条快讯</span>
        <span>第 {{ pagination.page }} / {{ totalPages }} 页</span>
      </div>

      <div v-if="loading" class="state-card">
        <strong>正在加载快讯</strong>
        <p>正在同步最新财经资讯，请稍候。</p>
      </div>
      <div v-else-if="error" class="state-card state-card--error">
        <strong>快讯加载失败</strong>
        <p>{{ error }}</p>
        <button class="btn btn-primary" type="button" @click="fetchNews(pagination.page)">重新加载</button>
      </div>
      <div v-else-if="!records.length" class="state-card">
        <strong>暂无匹配快讯</strong>
        <p>当前关键词下没有命中的财经快讯，可以尝试更换检索词。</p>
      </div>
      <div v-else class="news-list">
        <article v-for="item in records" :key="item.id || `${item.publishTime}-${item.title}`" class="news-card card">
          <div class="news-card__meta">
            <span class="tag">{{ item.source || 'Finance' }}</span>
            <time>{{ formatNewsTime(item.publishTime) }}</time>
          </div>
          <h2>{{ item.title }}</h2>
          <p>{{ item.summary || '暂无摘要' }}</p>
          <footer>
            <button class="btn btn-primary" type="button" @click="openSource(item)">打开原文</button>
            <button class="btn btn-muted" type="button" @click="searchByNews(item)">相关搜索</button>
          </footer>
        </article>
      </div>

      <div v-if="pagination.total > 0" class="news-pagination">
        <button class="btn btn-muted" type="button" :disabled="pagination.page <= 1" @click="fetchNews(pagination.page - 1)">
          上一页
        </button>
        <button class="btn btn-muted" type="button" :disabled="pagination.page >= totalPages" @click="fetchNews(pagination.page + 1)">
          下一页
        </button>
      </div>
    </section>
  </main>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getFinancialNews } from '@/api/news.js'
import { notifyInfo } from '@/utils/notify.js'

const PAGE_SIZE = 10

const router = useRouter()
const keywordInput = ref('')
const keyword = ref('')
const records = ref([])
const loading = ref(false)
const error = ref('')
const pagination = ref({
  total: 0,
  page: 1,
  size: PAGE_SIZE
})

const totalPages = computed(() => Math.max(1, Math.ceil((pagination.value.total || 0) / PAGE_SIZE)))

onMounted(() => {
  fetchNews(1).catch(() => {})
})

async function fetchNews(page = 1) {
  loading.value = true
  error.value = ''

  try {
    const result = await getFinancialNews({
      keyword: keyword.value || undefined,
      page,
      size: PAGE_SIZE
    })

    records.value = Array.isArray(result?.records) ? result.records : []
    pagination.value = {
      total: Number(result?.total || 0),
      page: Number(result?.page || page),
      size: Number(result?.size || PAGE_SIZE)
    }
  } catch (requestError) {
    records.value = []
    error.value = requestError?.message || '财经快讯加载失败'
  } finally {
    loading.value = false
  }
}

function applyKeyword() {
  keyword.value = keywordInput.value
  fetchNews(1).catch(() => {})
}

function resetKeyword() {
  keywordInput.value = ''
  keyword.value = ''
  fetchNews(1).catch(() => {})
}

function openSource(item) {
  if (item?.url && typeof window !== 'undefined' && typeof window.open === 'function') {
    window.open(item.url, '_blank', 'noopener,noreferrer')
    return
  }

  notifyInfo('当前快讯暂无源站链接，已为你保留相关搜索入口')
  searchByNews(item)
}

function searchByNews(item) {
  const text = String(item?.title || item?.summary || '').trim()
  if (!text) {
    return
  }

  router.push(`/search?q=${encodeURIComponent(text)}`)
}

function formatNewsTime(value) {
  if (!value) {
    return '--'
  }

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return String(value)
  }

  return date.toLocaleString('zh-CN')
}
</script>

<style scoped>
.news-shell {
  display: grid;
  gap: 24px;
}

.news-head {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: end;
}

.news-head__eyebrow {
  margin: 0 0 10px;
  color: var(--color-primary);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.news-head h1 {
  margin: 0 0 10px;
  font-size: 34px;
}

.news-head p:last-child {
  margin: 0;
  color: var(--color-text-secondary);
}

.news-search {
  width: min(440px, 100%);
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto;
  gap: 12px;
}

.news-summary {
  display: flex;
  align-items: center;
  gap: 14px;
}

.news-summary strong {
  font-size: 28px;
}

.news-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.news-card {
  display: grid;
  gap: 16px;
  padding: 24px;
}

.news-card__meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  color: var(--color-text-secondary);
}

.news-card h2 {
  margin: 0;
  font-size: 20px;
  line-height: 1.5;
}

.news-card p {
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.8;
}

.news-card footer,
.news-pagination {
  display: flex;
  gap: 12px;
}

.state-card {
  display: grid;
  gap: 12px;
  padding: 30px;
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

@media (max-width: 960px) {
  .news-head,
  .news-search,
  .news-list {
    grid-template-columns: 1fr;
  }

  .news-head {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
