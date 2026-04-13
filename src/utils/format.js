import dayjs from 'dayjs'

export function formatNumber(num) {
  if (num == null || isNaN(num)) return ''
  const parts = String(num).split('.')
  parts[0] = parts[0].replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return parts.join('.')
}

export function formatCompactNumber(num, maximumFractionDigits = 2) {
  if (num == null || isNaN(num)) return ''

  return new Intl.NumberFormat('zh-CN', {
    minimumFractionDigits: 0,
    maximumFractionDigits
  }).format(Number(num))
}

export function formatPercent(val) {
  if (val == null || isNaN(val)) return ''
  return `${(val * 100).toFixed(1)}%`
}

export function formatDate(dateStr) {
  if (!dateStr) return ''
  return dayjs(dateStr).format('YYYY-MM-DD')
}

export function formatDateTime(dateStr) {
  if (!dateStr) return ''
  return dayjs(dateStr).format('YYYY-MM-DD HH:mm')
}

export function getStockMarket(code) {
  const normalizedCode = String(code || '').trim()

  if (/^\d{5}$/.test(normalizedCode)) {
    return 'HK'
  }

  if (/^[689]\d{5}$/.test(normalizedCode)) {
    return 'SH'
  }

  if (/^[023]\d{5}$/.test(normalizedCode)) {
    return 'SZ'
  }

  if (/^[48]\d{5}$/.test(normalizedCode)) {
    return 'BJ'
  }

  return ''
}

export function formatStockSymbol(code) {
  const normalizedCode = String(code || '').trim()
  if (!normalizedCode) {
    return ''
  }

  const market = getStockMarket(normalizedCode)
  return market ? `${normalizedCode}.${market}` : normalizedCode
}
