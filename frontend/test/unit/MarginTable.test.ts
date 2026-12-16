import { describe, expect, it } from 'vitest'
import { mountSuspended } from '@nuxt/test-utils/runtime'
import MarginTable from '~/components/MarginTable.vue'
import type { MarginReport } from '~~/shared/types/api'

const report: MarginReport = {
  storeName: '測試店',
  targetMarginPct: 65,
  maxCostRatioPct: 35,
  dishes: [
    { id: 1, name: '正常的菜', price: 220, cost: 50.75, costRatioPct: 23.1, previousCostRatioPct: 23.1, belowTarget: false, suggestedPrice: null },
    { id: 2, name: '<img src=x onerror="alert(1)">沙拉', price: 125, cost: 45.7, costRatioPct: 36.6, previousCostRatioPct: 33.4, belowTarget: true, suggestedPrice: 135 },
  ],
}

describe('MarginTable', () => {
  it('lists dishes below target first with the suggested price', async () => {
    const wrapper = await mountSuspended(MarginTable, { props: { report, showChange: true } })
    const rows = wrapper.findAll('tbody tr')

    expect(rows[0]!.text()).toContain('沙拉')
    expect(rows[0]!.text()).toContain('33.4% →')
    expect(rows[0]!.text()).toContain('36.6%')
    expect(rows[0]!.text()).toContain('$135')
    expect(rows[0]!.text()).toContain('$45.70')
    expect(rows[1]!.text()).toContain('正常')
  })

  it('renders HTML in dish names as plain text (XSS)', async () => {
    const wrapper = await mountSuspended(MarginTable, { props: { report } })

    expect(wrapper.find('img').exists()).toBe(false)
    expect(wrapper.text()).toContain('<img src=x onerror="alert(1)">沙拉')
  })
})
