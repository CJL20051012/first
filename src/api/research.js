import apiClient from './client.js'
import { canUseDevFallback, createDevPage } from './dev-fallback.js'
import { readLocalState, writeLocalState } from '../utils/local-state.js'

const DRAFT_STORAGE_KEY = 'financial-assistant:research-drafts'
const offlineErrorCodes = new Set([
  'ERR_NETWORK',
  'ECONNABORTED',
  'ECONNREFUSED',
  'ETIMEDOUT',
  'ENOTFOUND'
])

function canUseOfflineDraftFallback(error) {
  if (error?.response) {
    return false
  }

  const code = String(error?.code || '')
  const message = String(error?.message || error || '')

  return (
    offlineErrorCodes.has(code) ||
    /Network Error|Failed to fetch|ERR_CONNECTION_REFUSED|ECONNREFUSED|timeout/i.test(message)
  )
}

function normalizeDraftId(id, fallbackSeed = Date.now()) {
  if (id == null || id === '') {
    return fallbackSeed
  }

  const numericId = Number(id)
  return Number.isFinite(numericId) ? numericId : fallbackSeed
}

function normalizeDraftRecord(draft = {}, index = 0) {
  const now = new Date().toISOString()

  return {
    id: normalizeDraftId(draft.id, Date.now() + index),
    title: String(draft.title || '未命名研报草稿').trim() || '未命名研报草稿',
    stockCode: String(draft.stockCode || '').trim(),
    content: String(draft.content || ''),
    source: String(draft.source || 'manual').trim() || 'manual',
    status: String(draft.status || 'draft').trim() || 'draft',
    createTime: draft.createTime || draft.updateTime || now,
    updateTime: draft.updateTime || draft.createTime || now
  }
}

function sortDraftsByUpdateTime(drafts) {
  return [...drafts].sort((left, right) => {
    const leftTime = new Date(left.updateTime || left.createTime || 0).getTime()
    const rightTime = new Date(right.updateTime || right.createTime || 0).getTime()
    return rightTime - leftTime
  })
}

function readOfflineDrafts() {
  const drafts = readLocalState(DRAFT_STORAGE_KEY, [])
  if (!Array.isArray(drafts)) {
    return []
  }

  return sortDraftsByUpdateTime(drafts.map((draft, index) => normalizeDraftRecord(draft, index)))
}

function writeOfflineDrafts(drafts) {
  return writeLocalState(
    DRAFT_STORAGE_KEY,
    sortDraftsByUpdateTime(drafts).map((draft, index) => normalizeDraftRecord(draft, index))
  )
}

function upsertOfflineDraft(id, payload = {}) {
  const drafts = readOfflineDrafts()
  const now = new Date().toISOString()
  const normalizedId = normalizeDraftId(id)
  const existing = drafts.find((draft) => draft.id === normalizedId)
  const draft = normalizeDraftRecord({
    ...(existing || {}),
    ...payload,
    id: normalizedId,
    status: payload.status || existing?.status || 'draft',
    createTime: existing?.createTime || payload.createTime || now,
    updateTime: now
  })
  const nextDrafts = [draft, ...drafts.filter((item) => item.id !== normalizedId)]
  writeOfflineDrafts(nextDrafts)
  return draft
}

function removeOfflineDraft(id) {
  const normalizedId = normalizeDraftId(id)
  const drafts = readOfflineDrafts()
  writeOfflineDrafts(drafts.filter((draft) => draft.id !== normalizedId))
}

export function getResearchReport(code, year) {
  return apiClient.get(`/research/report/${code}`, {
    params: year ? { year } : {}
  })
}

export function saveResearchReport(payload) {
  return apiClient.post('/research/report/save', payload)
}

export async function getResearchReports(params = {}) {
  return apiClient.get('/research/reports', { params })
}

export function getResearchReportSnapshot(id) {
  return apiClient.get(`/research/reports/${id}`)
}

export async function createResearchDraft(payload = {}) {
  try {
    return await apiClient.post('/research/drafts', payload)
  } catch (error) {
    if (canUseDevFallback(error) || canUseOfflineDraftFallback(error)) {
      return upsertOfflineDraft(Date.now(), {
        title: payload.title,
        stockCode: payload.stockCode,
        content: payload.content,
        source: payload.source || 'manual',
        status: 'draft'
      })
    }

    throw error
  }
}

export async function getResearchDrafts(params = {}) {
  try {
    return await apiClient.get('/research/drafts', { params })
  } catch (error) {
    if (canUseDevFallback(error) || canUseOfflineDraftFallback(error)) {
      return createDevPage(readOfflineDrafts(), params)
    }

    throw error
  }
}

export async function getResearchDraft(id) {
  try {
    return await apiClient.get(`/research/drafts/${id}`)
  } catch (error) {
    if (canUseDevFallback(error) || canUseOfflineDraftFallback(error)) {
      const draft = readOfflineDrafts().find((item) => item.id === normalizeDraftId(id))
      if (draft) {
        return draft
      }
    }

    throw error
  }
}

export async function updateResearchDraft(id, payload = {}) {
  try {
    return await apiClient.put(`/research/drafts/${id}`, payload)
  } catch (error) {
    if (canUseDevFallback(error) || canUseOfflineDraftFallback(error)) {
      upsertOfflineDraft(id, payload)
      return { success: true, offlineFallback: true }
    }

    throw error
  }
}

export async function deleteResearchDraft(id) {
  try {
    return await apiClient.delete(`/research/drafts/${id}`)
  } catch (error) {
    if (canUseDevFallback(error) || canUseOfflineDraftFallback(error)) {
      removeOfflineDraft(id)
      return { success: true, offlineFallback: true }
    }

    throw error
  }
}
