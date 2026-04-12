import { ref } from 'vue'
import { getAIInterpretation } from '@/api/stock.js'

export function useAI() {
  const content = ref('')
  const loading = ref(false)
  const error = ref('')

  async function fetchAI(code, year) {
    loading.value = true
    error.value = ''

    try {
      const result = await getAIInterpretation(code, year)
      content.value = typeof result === 'string' ? result : (result?.content || '')
      if (!content.value) {
        error.value = '暂无 AI 解读'
      }
    } catch (fetchError) {
      content.value = ''
      error.value = fetchError?.message || 'AI 解读加载失败'
    } finally {
      loading.value = false
    }
  }

  return {
    content,
    loading,
    error,
    fetchAI,
    reload: fetchAI
  }
}
