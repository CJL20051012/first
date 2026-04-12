import { describe, expect, it, vi } from 'vitest'
import { useAI } from '../useAI.js'

vi.mock('../../api/stock.js', () => ({
  getAIInterpretation: vi.fn()
}))

import { getAIInterpretation } from '../../api/stock.js'

describe('useAI', () => {
  it('returns initial state', () => {
    const { content, loading, error } = useAI()
    expect(content.value).toBe('')
    expect(loading.value).toBe(false)
    expect(error.value).toBe('')
  })

  it('stores AI content on success', async () => {
    getAIInterpretation.mockResolvedValue({ content: 'AI 摘要' })
    const { content, error, fetchAI } = useAI()

    await fetchAI('600519', 2024)

    expect(content.value).toBe('AI 摘要')
    expect(error.value).toBe('')
  })
})