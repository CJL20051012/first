import { beforeEach, describe, expect, it, vi } from 'vitest'
import apiClient from '../client.js'
import {
  createResearchDraft,
  deleteResearchDraft,
  getResearchDraft,
  getResearchDrafts,
  updateResearchDraft
} from '../research.js'

vi.mock('../client.js', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn()
  }
}))

const draftStorageKey = 'financial-assistant:research-drafts'

describe('research api', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  it('requests research drafts from the backend', async () => {
    const pageResult = {
      records: [{ id: 1, title: 'Draft One' }],
      total: 1,
      page: 1,
      size: 8
    }
    apiClient.get.mockResolvedValue(pageResult)

    await expect(getResearchDrafts({ page: 1, size: 8 })).resolves.toEqual(pageResult)
    expect(apiClient.get).toHaveBeenCalledWith('/research/drafts', {
      params: { page: 1, size: 8 }
    })
  })

  it('creates a research draft through the backend', async () => {
    const payload = {
      title: 'Draft One',
      stockCode: '600519',
      content: 'Initial content',
      source: 'manual'
    }
    const response = { id: 9, ...payload, status: 'draft' }
    apiClient.post.mockResolvedValue(response)

    await expect(createResearchDraft(payload)).resolves.toEqual(response)
    expect(apiClient.post).toHaveBeenCalledWith('/research/drafts', payload)
  })

  it('returns offline draft pages when the backend is unavailable', async () => {
    localStorage.setItem(
      draftStorageKey,
      JSON.stringify([
        {
          id: 11,
          title: 'Offline Draft',
          stockCode: '000001',
          content: 'offline',
          source: 'manual',
          status: 'draft',
          createTime: '2026-04-18T08:00:00',
          updateTime: '2026-04-18T09:00:00'
        }
      ])
    )
    apiClient.get.mockRejectedValue(Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' }))

    await expect(getResearchDrafts({ page: 1, size: 8 })).resolves.toEqual({
      records: [
        {
          id: 11,
          title: 'Offline Draft',
          stockCode: '000001',
          content: 'offline',
          source: 'manual',
          status: 'draft',
          createTime: '2026-04-18T08:00:00',
          updateTime: '2026-04-18T09:00:00'
        }
      ],
      total: 1,
      page: 1,
      size: 8
    })
  })

  it('reads a single draft from offline storage when needed', async () => {
    localStorage.setItem(
      draftStorageKey,
      JSON.stringify([
        {
          id: 21,
          title: 'Offline Detail',
          stockCode: '600519',
          content: 'detail',
          source: 'manual',
          status: 'draft',
          createTime: '2026-04-18T08:00:00',
          updateTime: '2026-04-18T09:00:00'
        }
      ])
    )
    apiClient.get.mockRejectedValue(Object.assign(new Error('Failed to fetch'), { code: 'ERR_NETWORK' }))

    await expect(getResearchDraft(21)).resolves.toEqual({
      id: 21,
      title: 'Offline Detail',
      stockCode: '600519',
      content: 'detail',
      source: 'manual',
      status: 'draft',
      createTime: '2026-04-18T08:00:00',
      updateTime: '2026-04-18T09:00:00'
    })
  })

  it('updates drafts in offline storage during fallback', async () => {
    localStorage.setItem(
      draftStorageKey,
      JSON.stringify([
        {
          id: 31,
          title: 'Old Draft',
          stockCode: '600519',
          content: 'before',
          source: 'manual',
          status: 'draft',
          createTime: '2026-04-18T08:00:00',
          updateTime: '2026-04-18T08:30:00'
        }
      ])
    )
    apiClient.put.mockRejectedValue(Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' }))

    await expect(
      updateResearchDraft(31, {
        title: 'Updated Draft',
        stockCode: '600519',
        content: 'after',
        source: 'manual'
      })
    ).resolves.toEqual({ success: true, offlineFallback: true })

    expect(JSON.parse(localStorage.getItem(draftStorageKey))).toEqual(
      expect.arrayContaining([
        expect.objectContaining({
          id: 31,
          title: 'Updated Draft',
          content: 'after'
        })
      ])
    )
  })

  it('deletes drafts in offline storage during fallback', async () => {
    localStorage.setItem(
      draftStorageKey,
      JSON.stringify([
        {
          id: 41,
          title: 'Delete Me',
          stockCode: '',
          content: '',
          source: 'manual',
          status: 'draft',
          createTime: '2026-04-18T08:00:00',
          updateTime: '2026-04-18T08:30:00'
        }
      ])
    )
    apiClient.delete.mockRejectedValue(Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' }))

    await expect(deleteResearchDraft(41)).resolves.toEqual({ success: true, offlineFallback: true })
    expect(JSON.parse(localStorage.getItem(draftStorageKey))).toEqual([])
  })
})
