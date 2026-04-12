import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import fc from 'fast-check'
import GeometricCharacter from '../GeometricCharacter.vue'

/**
 * Feature: login-compare-search-backend, Property 5: GeometricCharacter 结构完整性
 * Validates: Requirements 3.2
 *
 * For any valid shape type ('purple-rect', 'black-rect', 'orange-semi', 'yellow-round'),
 * the rendered GeometricCharacter component should contain exactly 2 "eye" elements
 * and 1 "mouth" element.
 */
describe('GeometricCharacter - Property 5: 结构完整性', () => {
  it('should contain exactly 2 .eye elements and 1 .mouth element for any valid shape', () => {
    fc.assert(
      fc.property(
        fc.constantFrom('purple-rect', 'black-rect', 'orange-semi', 'yellow-round'),
        (shape) => {
          const wrapper = mount(GeometricCharacter, {
            props: { shape }
          })

          const eyes = wrapper.findAll('.eye')
          const mouths = wrapper.findAll('.mouth')

          expect(eyes).toHaveLength(2)
          expect(mouths).toHaveLength(1)

          wrapper.unmount()
        }
      ),
      { numRuns: 100 }
    )
  })
})
