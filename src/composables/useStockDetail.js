import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAI } from '@/composables/useAI.js'
import { AUTH_COPY } from '@/constants/auth-copy.js'
import { useResearchReportStore } from '@/stores/research-report.js'
import { useStockStore } from '@/stores/stock.js'
import { useUserStore } from '@/stores/user.js'
import { notifyError, notifyInfo, notifySuccess } from '@/utils/notify.js'

export function useStockDetail(stockCode) {
  const router = useRouter()
  const stockStore = useStockStore()
  const userStore = useUserStore()
  const reportStore = useResearchReportStore()
  const { content, loading, error, provider, source, fallback, generatedAt, fetchAI, reload } =
    useAI()
  const favoriteFeedback = ref('')

  const currentFinancial = computed(
    () => stockStore.financialDataByYear[stockStore.selectedYear] || null
  )
  const isFavorited = computed(() =>
    userStore.favorites.some((item) => item.code === stockCode.value)
  )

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
      favoriteFeedback.value = AUTH_COPY.loginFirstForFavorite
      notifyInfo(AUTH_COPY.loginFirstForFavorite)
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
        notifySuccess('已从观察池移除')
      } else {
        await userStore.addFavorite(stock)
        notifySuccess('已加入观察池')
      }
      favoriteFeedback.value = ''
    } catch (favoriteError) {
      favoriteFeedback.value = favoriteError?.message || '观察池操作失败，请稍后重试'
      notifyError(favoriteFeedback.value)
    }
  }

  async function generateResearchReport() {
    const code = stockCode.value
    const year = stockStore.selectedYear
    const name = stockStore.currentStock?.name || code

    await reportStore.generateReport(code, year, name)
    notifySuccess('结构化研究报告已生成')
    return reportStore.currentReport
  }

  async function ensureReportReady() {
    if (
      reportStore.currentReport &&
      reportStore.currentCode === stockCode.value &&
      reportStore.currentYear === stockStore.selectedYear
    ) {
      return reportStore.currentReport
    }

    return generateResearchReport()
  }

  async function saveResearchReport() {
    if (!userStore.isLoggedIn) {
      notifyInfo('请先登录后再保存研究报告')
      await router.push('/login')
      return false
    }

    await ensureReportReady()
    await reportStore.saveCurrentReport()
    notifySuccess('研究报告快照已保存')
    return true
  }

  async function exportMarkdownReport() {
    await ensureReportReady()
    reportStore.exportMarkdown(reportStore.currentReport, {
      stockCode: stockCode.value,
      stockName: stockStore.currentStock?.name || stockCode.value,
      year: stockStore.selectedYear
    })
    notifySuccess('Markdown 报告已导出')
    return true
  }

  async function exportPrintHtml() {
    await ensureReportReady()
    reportStore.exportPrintHtml(reportStore.currentReport, {
      stockCode: stockCode.value,
      stockName: stockStore.currentStock?.name || stockCode.value,
      year: stockStore.selectedYear
    })
    notifySuccess('打印友好 HTML 已导出')
    return true
  }

  async function printResearchReport() {
    await ensureReportReady()
    reportStore.printCurrentReport(reportStore.currentReport, {
      stockCode: stockCode.value,
      stockName: stockStore.currentStock?.name || stockCode.value,
      year: stockStore.selectedYear
    })
    return true
  }

  return {
    aiContent: content,
    aiLoading: loading,
    aiError: error,
    aiProvider: provider,
    aiSource: source,
    aiFallback: fallback,
    aiGeneratedAt: generatedAt,
    favoriteFeedback,
    currentFinancial,
    isFavorited,
    ensureFavoritesLoaded,
    loadDetail,
    toggleFavorite,
    fetchAI,
    reloadAI: reload,
    generateResearchReport,
    saveResearchReport,
    exportMarkdownReport,
    exportPrintHtml,
    printResearchReport,
    reportStore
  }
}
