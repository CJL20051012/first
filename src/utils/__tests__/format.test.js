import { describe, it, expect } from 'vitest'
import fc from 'fast-check'
import { formatCompactNumber, formatDate, formatNumber, formatPercent, formatStockSymbol, getStockMarket } from '../format.js'

describe('format utils property tests', () => {
  it('formatNumber round-trip keeps the original digits after removing commas', () => {
    fc.assert(
      fc.property(fc.nat(), (n) => {
        const formatted = formatNumber(n)
        expect(formatted.replace(/,/g, '')).toBe(n.toString())
      }),
      { numRuns: 100 }
    )
  })

  it('formatPercent round-trip stays close to v * 100', () => {
    fc.assert(
      fc.property(
        fc.integer({ min: 0, max: 1000 }).map((i) => i / 1000),
        (v) => {
          const formatted = formatPercent(v)
          const parsed = parseFloat(formatted)
          expect(Math.abs(parsed - v * 100)).toBeLessThanOrEqual(0.1)
        }
      ),
      { numRuns: 100 }
    )
  })

  it('formatDate output matches YYYY-MM-DD pattern', () => {
    fc.assert(
      fc.property(
        fc.date({ min: new Date('1970-01-01'), max: new Date('2099-12-31') }),
        (d) => {
          const dateStr = d.toISOString()
          const result = formatDate(dateStr)
          expect(result).toMatch(/^\d{4}-\d{2}-\d{2}$/)
        }
      ),
      { numRuns: 100 }
    )
  })

  it('maps stock codes to the expected market suffix', () => {
    expect(getStockMarket('600519')).toBe('SH')
    expect(getStockMarket('300750')).toBe('SZ')
    expect(getStockMarket('00700')).toBe('HK')
    expect(getStockMarket('430047')).toBe('BJ')
    expect(getStockMarket('')).toBe('')
  })

  it('formats stock symbols with the inferred market suffix', () => {
    expect(formatStockSymbol('600519')).toBe('600519.SH')
    expect(formatStockSymbol('300750')).toBe('300750.SZ')
    expect(formatStockSymbol('00700')).toBe('00700.HK')
    expect(formatStockSymbol('abc')).toBe('abc')
  })

  it('formats compact decimals with grouping and trimmed precision', () => {
    expect(formatCompactNumber(1741.4406995824997)).toBe('1,741.44')
    expect(formatCompactNumber(37)).toBe('37')
    expect(formatCompactNumber(null)).toBe('')
  })
})
