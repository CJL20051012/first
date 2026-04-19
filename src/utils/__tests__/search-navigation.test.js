import { describe, expect, it, vi } from 'vitest'
import {
  buildSearchTarget,
  isStockCode,
  normalizeSearchKeyword,
  routeBySearchKeyword
} from '../search-navigation.js'

describe('search-navigation', () => {
  it('normalizes input and recognizes exact stock codes', () => {
    expect(normalizeSearchKeyword(' 600519 ')).toBe('600519')
    expect(isStockCode('600519')).toBe(true)
    expect(isStockCode('600519.SH')).toBe(false)
    expect(isStockCode('maotai')).toBe(false)
  })

  it('builds the correct route target for stocks and keywords', () => {
    expect(buildSearchTarget('600519')).toBe('/stock/600519')
    expect(buildSearchTarget('白酒 龙头')).toBe('/search?q=%E7%99%BD%E9%85%92%20%E9%BE%99%E5%A4%B4')
    expect(buildSearchTarget('   ')).toBeNull()
  })

  it('routes valid searches and notifies on empty input', () => {
    const router = { push: vi.fn() }
    const notifyInfo = vi.fn()

    expect(routeBySearchKeyword(router, '', notifyInfo)).toBe(false)
    expect(notifyInfo).toHaveBeenCalledTimes(1)
    expect(router.push).not.toHaveBeenCalled()

    expect(routeBySearchKeyword(router, '600519', notifyInfo)).toBe(true)
    expect(router.push).toHaveBeenCalledWith('/stock/600519')
  })
})
