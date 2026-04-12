<template>
  <div class="page-container search-results-view">
    <section class="card">
      <h1 class="result-title">搜索结果</h1>
      <p v-if="store.keyword" class="result-count">关键词“{{ store.keyword }}”共匹配 {{ store.results.length }} 条结果</p>

      <div v-if="store.loading" class="status-block">搜索中...</div>
      <div v-else-if="store.error" class="status-block error">{{ store.error }}</div>
      <div v-else-if="store.results.length" class="results-grid">
        <div v-for="item in store.results" :key="item.code" class="result-card card">
          <div class="card-info">
            <span class="card-name">{{ item.name }}</span>
            <span class="card-code">{{ formatStockSymbol(item.code) }}</span>
            <span class="card-change" :class="item.change >= 0 ? 'up' : 'down'">
              {{ item.change >= 0 ? '+' : '' }}{{ Number(item.change || 0).toFixed(2) }}%
            </span>
          </div>
          <button class="detail-btn" type="button" @click="goToDetail(item.code)">查看详情</button>
        </div>
      </div>
      <div v-else class="status-block">
        <p v-if="store.keyword">未找到与“{{ store.keyword }}”相关的结果</p>
        <p v-else>请输入股票代码或公司名称开始搜索</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSearchStore } from '@/stores/search.js'
import { formatStockSymbol } from '@/utils/format.js'

const route = useRoute()
const router = useRouter()
const store = useSearchStore()

async function doSearch() {
  const keyword = String(route.query.q || '')
  try {
    await store.search(keyword)
  } catch {
    // Error state is already stored in the search store.
  }
}

function goToDetail(code) {
  router.push(`/stock/${code}`)
}

watch(() => route.query.q, doSearch)
onMounted(doSearch)
</script>

<style scoped>
.result-title {
  margin-bottom: 8px;
}

.result-count {
  margin-bottom: 20px;
  color: var(--color-text-secondary);
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.result-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.card-name {
  font-weight: 700;
}

.card-code {
  color: var(--color-text-tertiary);
}

.card-change.up {
  color: var(--color-up);
}

.card-change.down {
  color: var(--color-down);
}

.detail-btn {
  padding: 8px 18px;
  border-radius: 8px;
  background: var(--color-primary);
  color: #fff;
}

@media (max-width: 768px) {
  .results-grid {
    grid-template-columns: 1fr;
  }
}
</style>
