import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAI } from '@/composables/useAI.js'
import { useStockStore } from '@/stores/stock.js'
import { useUserStore } from '@/stores/user.js'
import { notifyError, notifyInfo, notifySuccess } from '@/utils/notify.js'

export function useStockDetail(stockCode) {
  const router = useRouter()
  const stockStore = useStockStore()
  const userStore = useUserStore()
  const { content, loading, error, fetchAI, reload } = useAI()
  const favoriteFeedback = ref('')

  const currentFinancial = computed(() => stockStore.financialDataByYear[stockStore.selectedYear] || null)
  const isFavorited = computed(() => userStore.favorites.some((item) => item.code === stockCode.value))

  async function ensureFavoritesLoaded() {
    if (!userStore.isLoggedIn || userStore.favoritesLoaded) {
      return
    }

    await userStore.fetchFavorites()
  }

  async function loadDetail(code) {
    favoriteFeedback.value = ''
    await stockStore.fetchStockData(code)
    await ensureFavoritesLoaded()

    if (stockStore.currentStock) {
      await fetchAI(code, stockStore.selectedYear)
    }
  }

  async function toggleFavorite() {
    if (!userStore.isLoggedIn) {
      favoriteFeedback.value = '请先登录后再收藏'
      notifyInfo('请先登录后再收藏')
      await router.push('/login')
      return
    }

    await ensureFavoritesLoaded()

    const stock = {
      code: stockCode.value,
      name: stockStore.currentStock?.name || stockCode.value
    }

    try {
      if (isFavorited.value) {
        await userStore.removeFavorite(stock.code)
        notifySuccess('已取消收藏')
      } else {
        await userStore.addFavorite(stock)
        notifySuccess('收藏成功')
      }
      favoriteFeedback.value = ''
    } catch (favoriteError) {
      favoriteFeedback.value = favoriteError?.message || '收藏操作失败，请稍后重试'
      notifyError(favoriteFeedback.value)
    }
  }

  function exportReport() {
    const financial = currentFinancial.value
    if (!financial) {
      notifyInfo('当前年份暂无可导出的财务数据')
      return false
    }

    const code = stockCode.value
    const name = stockStore.currentStock?.name || code
    const year = stockStore.selectedYear
    const lines = [
      `${name}（${code}）${year} 年财务摘要`,
      '='.repeat(32),
      `营业收入：${financial.revenue} 亿元`,
      `净利润：${financial.netProfit} 亿元`,
      `毛利率：${(financial.grossMargin * 100).toFixed(1)}%`,
      `ROE：${(financial.roe * 100).toFixed(1)}%`,
      `资产负债率：${(financial.debtRatio * 100).toFixed(1)}%`,
      `经营性现金流：${financial.operatingCashFlow} 亿元`,
      `营收同比增长：${(financial.yoyRevenue * 100).toFixed(1)}%`,
      `净利润同比增长：${(financial.yoyNetProfit * 100).toFixed(1)}%`,
      '',
      'AI 解读：',
      content.value || '暂无 AI 解读'
    ]

    const blob = new Blob([lines.join('\n')], { type: 'text/plain;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${name}_${year}_财务摘要.txt`
    link.click()
    URL.revokeObjectURL(url)
    notifySuccess('报告已导出')
    return true
  }

  return {
    aiContent: content,
    aiLoading: loading,
    aiError: error,
    favoriteFeedback,
    currentFinancial,
    isFavorited,
    ensureFavoritesLoaded,
    loadDetail,
    toggleFavorite,
    exportReport,
    fetchAI,
    reloadAI: reload
  }
}
