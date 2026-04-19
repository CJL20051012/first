import apiClient from './client.js'
import { canUseDevFallback, createDevPage } from './dev-fallback.js'
import { mockFavorites, mockHistory } from './mock.js'

const MAX_IMPORT_ROWS = 200
const MAX_IMPORT_FILE_SIZE = 1024 * 1024

function parseCsvLine(line) {
  const columns = []
  let current = ''
  let inQuotes = false

  for (let index = 0; index < line.length; index += 1) {
    const currentChar = line[index]
    if (currentChar === '"') {
      if (inQuotes && line[index + 1] === '"') {
        current += '"'
        index += 1
      } else {
        inQuotes = !inQuotes
      }
    } else if (currentChar === ',' && !inQuotes) {
      columns.push(current)
      current = ''
    } else {
      current += currentChar
    }
  }

  columns.push(current)
  return columns
}

function getCsvColumn(columns, index) {
  if (index >= columns.length) {
    return ''
  }

  return String(columns[index] || '').replace(/^\uFEFF/, '').trim()
}

async function readImportFileText(file) {
  if (typeof file?.text === 'function') {
    return file.text()
  }

  if (typeof FileReader !== 'undefined') {
    return new Promise((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '')
      reader.onerror = () => reject(reader.error || new Error('读取文件失败'))
      reader.readAsText(file, 'utf-8')
    })
  }

  if (typeof file?.arrayBuffer === 'function') {
    const buffer = await file.arrayBuffer()
    return new TextDecoder().decode(buffer)
  }

  return ''
}

async function createImportFallbackResult(file, type) {
  if (type !== 'favorites') {
    throw new Error('当前仅支持 favorites 类型导入')
  }
  if (!(file instanceof File) || !file.name?.toLowerCase().endsWith('.csv')) {
    throw new Error('仅支持导入 CSV 文件')
  }
  if (file.size > MAX_IMPORT_FILE_SIZE) {
    throw new Error('导入文件大小不能超过 1MB')
  }

  const content = await readImportFileText(file)
  const lines = content.replace(/\r\n/g, '\n').replace(/\r/g, '\n').split('\n')
  const headerLine = lines.shift()
  if (!headerLine) {
    throw new Error('CSV 文件不能为空')
  }

  const headerColumns = parseCsvLine(headerLine)
  if (getCsvColumn(headerColumns, 0) !== 'stockCode' || getCsvColumn(headerColumns, 1) !== 'stockName') {
    throw new Error('CSV 表头必须为 stockCode,stockName')
  }

  const seenCodes = new Set()
  const errors = []
  let total = 0
  let success = 0
  let skipped = 0

  for (const [index, rawLine] of lines.entries()) {
    if (!rawLine.trim()) {
      continue
    }

    total += 1
    if (total > MAX_IMPORT_ROWS) {
      throw new Error('CSV 数据行数不能超过 200 行')
    }

    const columns = parseCsvLine(rawLine)
    const stockCode = getCsvColumn(columns, 0)
    if (!/^\d{6}$/.test(stockCode)) {
      errors.push({
        line: index + 2,
        stockCode,
        message: '股票代码必须为 6 位数字'
      })
      continue
    }
    if (seenCodes.has(stockCode)) {
      skipped += 1
      continue
    }

    seenCodes.add(stockCode)
    success += 1
  }

  return {
    total,
    success,
    skipped,
    errors,
    devFallback: true
  }
}

export async function getFavorites(params = {}) {
  try {
    return await apiClient.get('/user/favorites', { params })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createDevPage(mockFavorites, params)
    }

    throw error
  }
}

export async function addFavorite(stock) {
  try {
    return await apiClient.post('/user/favorite', {
      stockCode: stock.code,
      stockName: stock.name
    })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return { success: true, devFallback: true }
    }

    throw error
  }
}

export async function removeFavorite(code) {
  try {
    return await apiClient.delete(`/user/favorite/${code}`)
  } catch (error) {
    if (canUseDevFallback(error)) {
      return { success: true, devFallback: true }
    }

    throw error
  }
}

export async function getHistory(params = {}) {
  try {
    return await apiClient.get('/user/history', { params })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createDevPage(mockHistory, params)
    }

    throw error
  }
}

export async function getPreferences() {
  try {
    return await apiClient.get('/user/preferences')
  } catch (error) {
    if (canUseDevFallback(error)) {
      return {
        compactMode: false,
        chartPreference: 'line',
        updateTime: null,
        devFallback: true
      }
    }

    throw error
  }
}

export async function updatePreferences(data) {
  try {
    return await apiClient.put('/user/preferences', data)
  } catch (error) {
    if (canUseDevFallback(error)) {
      return { success: true, devFallback: true }
    }

    throw error
  }
}

export async function upgradeMembership(payload) {
  try {
    return await apiClient.post('/user/membership/upgrade', payload)
  } catch (error) {
    if (canUseDevFallback(error)) {
      const now = Date.now()
      return {
        orderNo: `MEM${now}`,
        planCode: payload?.planCode || 'pro_yearly',
        planTitle: payload?.planCode === 'pro_monthly' ? '会员月卡' : payload?.planCode === 'pro_quarterly' ? '会员季卡' : '会员年卡',
        paymentChannel: payload?.paymentChannel || 'alipay',
        amount:
          payload?.planCode === 'pro_monthly'
            ? 39
            : payload?.planCode === 'pro_quarterly'
              ? 99
              : 299,
        currency: 'CNY',
        status: 'PENDING_PAYMENT',
        message: '升级订单已创建，请在 30 分钟内完成支付。',
        expiresAt: new Date(now + 30 * 60 * 1000).toISOString(),
        devFallback: true
      }
    }

    throw error
  }
}

export async function importUserData(file, type = 'favorites') {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', type)

  try {
    return await apiClient.post('/user/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createImportFallbackResult(file, type)
    }

    throw error
  }
}

export async function saveResearchNote(payload) {
  try {
    return await apiClient.post('/research/note', payload)
  } catch (error) {
    if (canUseDevFallback(error)) {
      return { success: true, devFallback: true }
    }

    throw error
  }
}

export async function getResearchNote(stockCode) {
  try {
    return await apiClient.get(`/research/note/${stockCode}`)
  } catch (error) {
    if (canUseDevFallback(error)) {
      return {
        stockCode,
        tags: '',
        note: '',
        researchStatus: 'watching',
        devFallback: true
      }
    }

    throw error
  }
}
