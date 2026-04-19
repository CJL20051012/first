import { ref } from 'vue'
import { getAIInterpretation } from '@/api/stock.js'

export function useAI() {
  const content = ref('')
  const loading = ref(false)
  const error = ref('')
  const provider = ref('')
  const source = ref('')
  const fallback = ref(false)
  const generatedAt = ref('')

  async function fetchAI(code, year) {
    loading.value = true
    error.value = ''

    try {
      const result = await getAIInterpretation(code, year)
      content.value = typeof result === 'string' ? result : (result?.content || '')
      provider.value = typeof result === 'string' ? '' : (result?.provider || '')
      source.value = typeof result === 'string' ? '' : (result?.source || '')
      fallback.value = Boolean(typeof result === 'string' ? false : result?.fallback)
      generatedAt.value = typeof result === 'string' ? '' : (result?.generatedAt || '')
      if (!content.value) {
        error.value = '暂无 AI 解读'
      }
    } catch (fetchError) {
      content.value = ''
      provider.value = ''
      source.value = ''
      fallback.value = false
      generatedAt.value = ''
      error.value = fetchError?.message || 'AI 解读加载失败'
    } finally {
      loading.value = false
    }
  }

  return {
    content,
    loading,
    error,
    provider,
    source,
    fallback,
    generatedAt,
    fetchAI,
    reload: fetchAI
  }
}
