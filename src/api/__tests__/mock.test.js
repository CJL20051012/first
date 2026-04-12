import { describe, expect, it } from 'vitest'
import fc from 'fast-check'
import { mockStockDetail } from '../mock.js'

describe('Mock data property tests', () => {
  it('keeps required stock detail fields for known stock codes', () => {
    fc.assert(
      fc.property(fc.constantFrom('600519', '300750', '002594', '601318'), (code) => {
        const data = mockStockDetail[code]

        expect(data).toBeDefined()
        expect(data.code).toBe(code)
        expect(data.name).toBeTruthy()
        expect(data).toHaveProperty('industry')
        expect(data).toHaveProperty('listingDate')
        expect(data).toHaveProperty('marketCap')
      }),
      { numRuns: 100 }
    )
  })
})
