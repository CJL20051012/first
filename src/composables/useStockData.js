import { ref } from 'vue'
import { getFinancialData, getStockDetail } from '@/api/stock.js'

export function useStockData() {
  const stockInfo = ref(null)
  const financialData = ref(null)
  const loading = ref(false)

  async function fetchData(code, year) {
    loading.value = true
    try {
      const [detail, financial] = await Promise.all([
        getStockDetail(code),
        getFinancialData(code, year)
      ])
      stockInfo.value = detail
      financialData.value = financial
    } catch {
      stockInfo.value = null
      financialData.value = null
    } finally {
      loading.value = false
    }
  }

  return { stockInfo, financialData, loading, fetchData }
}
