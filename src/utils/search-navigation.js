export function normalizeSearchKeyword(value) {
  return String(value || '').trim()
}

export function isStockCode(value) {
  return /^\d{6}$/.test(normalizeSearchKeyword(value))
}

export function buildSearchTarget(value) {
  const keyword = normalizeSearchKeyword(value)

  if (!keyword) {
    return null
  }

  if (isStockCode(keyword)) {
    return `/stock/${keyword}`
  }

  return `/search?q=${encodeURIComponent(keyword)}`
}

export function routeBySearchKeyword(router, value, notifyInfo) {
  const target = buildSearchTarget(value)

  if (!target) {
    notifyInfo?.('请输入股票代码、公司名称或研报关键词')
    return false
  }

  router.push(target)
  return true
}
