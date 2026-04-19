import { describe, expect, it, vi } from 'vitest'
import { useAI } from '../useAI.js'

vi.mock('@/api/stock.js', () => ({
  getAIInterpretation: vi.fn()
}))

import { getAIInterpretation } from '@/api/stock.js'

describe('useAI', () => {
  it('returns initial state', () => {
    const { content, loading, error } = useAI()

    expect(content.value).toBe('')
    expect(loading.value).toBe(false)
    expect(error.value).toBe('')
  })

  it('stores AI content and metadata on success', async () => {
    getAIInterpretation.mockResolvedValue({
      content: 'AI summary',
      provider: 'deepseek',
      source: 'deepseek',
      fallback: false,
      generatedAt: '2026-04-13T21:30:00'
    })

    const { content, error, provider, source, fallback, generatedAt, fetchAI } = useAI()
    await fetchAI('600519', 2024)

    expect(content.value).toBe('AI summary')
    expect(error.value).toBe('')
    expect(provider.value).toBe('deepseek')
    expect(source.value).toBe('deepseek')
    expect(fallback.value).toBe(false)
    expect(generatedAt.value).toBe('2026-04-13T21:30:00')
  })
})
