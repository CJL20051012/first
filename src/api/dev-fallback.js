const networkErrorCodes = new Set([
  'ERR_NETWORK',
  'ECONNABORTED',
  'ECONNREFUSED',
  'ETIMEDOUT',
  'ENOTFOUND'
])

export function canUseDevFallback(error) {
  if (!import.meta.env.DEV || error?.response) {
    return false
  }

  const code = String(error?.code || '')
  const message = String(error?.message || error || '')

  return (
    networkErrorCodes.has(code) ||
    /Network Error|Failed to fetch|ERR_CONNECTION_REFUSED|ECONNREFUSED|timeout/i.test(message)
  )
}

export function createDevPage(records, params = {}) {
  const source = Array.isArray(records) ? records : []
  const page = Math.max(Number(params.page || 1), 1)
  const size = Math.max(Number(params.size || source.length || 20), 1)
  const start = (page - 1) * size

  return {
    records: source.slice(start, start + size),
    total: source.length,
    page,
    size
  }
}
