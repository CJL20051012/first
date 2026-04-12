<template>
  <div class="page-container home-view">
    <section class="hero card">
      <h1 class="hero-title">财报智能解读助手</h1>
      <p class="hero-subtitle">AI 帮你更快读懂上市公司财报、关键趋势与公司质地。</p>
      <form class="hero-search" @submit.prevent="handleSearch">
        <input
          v-model="searchCode"
          class="hero-search-input"
          type="text"
          placeholder="输入股票代码或关键词，如 600519"
        />
        <button class="hero-search-btn" type="submit">开始解读</button>
      </form>
    </section>

    <section class="hot-section">
      <h2 class="hot-title">热门推荐</h2>
      <div v-if="stockStore.hotStocksLoading" class="status-block">正在加载热门股票...</div>
      <div v-else-if="stockStore.hotStocksError" class="status-block error hot-state-error">{{ stockStore.hotStocksError }}</div>
      <div v-else-if="stockStore.hotStocks.length" class="hot-grid">
        <StockCard
          v-for="stock in stockStore.hotStocks"
          :key="stock.code"
          :name="stock.name"
          :code="stock.code"
          :change="stock.change"
          @click="handleCardClick(stock.code)"
        />
      </div>
      <p v-else class="status-block">暂无热门股票</p>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import StockCard from '@/components/StockCard.vue'
import { useStockStore } from '@/stores/stock.js'

const router = useRouter()
const stockStore = useStockStore()
const searchCode = ref('')
const exactCodePattern = /^[0-9]{6}$/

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

onMounted(() => {
  stockStore.fetchHotStocks().catch(() => {})
})
</script>

<style scoped>
.home-view {
  display: grid;
  gap: 32px;
}

.hero {
  text-align: center;
  padding: 56px 24px;
}

.hero-title {
  font-size: 42px;
  margin-bottom: 12px;
}

.hero-subtitle {
  font-size: 18px;
  color: var(--color-text-secondary);
  margin-bottom: 28px;
}

.hero-search {
  max-width: 560px;
  margin: 0 auto;
  display: flex;
  gap: 12px;
}

.hero-search-input {
  flex: 1;
  height: 48px;
  padding: 0 16px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 10px;
}

.hero-search-btn {
  height: 48px;
  padding: 0 24px;
  border-radius: 10px;
  background: var(--color-primary);
  color: #fff;
  font-weight: 600;
}

.hot-title {
  margin-bottom: 16px;
}

.hot-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}

@media (max-width: 768px) {
  .hero-title {
    font-size: 28px;
  }

  .hero-search {
    flex-direction: column;
  }

  .hot-grid {
    grid-template-columns: 1fr;
  }
}
</style>
