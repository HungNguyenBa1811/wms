import { createMemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { setToken } from '~/shared/api'
import { fresh, makeToken, pageOf, stubApi, stubStorage } from '~/test/browser'
import { checkPeriod } from './filters'
import { leadTime, share } from './numbers'
import { reportsRoute } from './routes'

async function open(path: string) {
  const router = createMemoryRouter([fresh(reportsRoute)], { initialEntries: [path] })
  await vi.waitFor(() => expect(router.state.initialized).toBe(true))
  return router
}

const loaded = (router: Awaited<ReturnType<typeof open>>) => Object.values(router.state.loaderData).at(-1)

beforeEach(() => {
  stubStorage()
  setToken(makeToken({ role: 'ADMIN' }))
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 26, 9) })
  vi.stubGlobal('location', { href: 'http://app/reports/movements' })
})
afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

test('the inbound trend covers the last 30 days and fills days without receipts', async () => {
  const calls = stubApi({
    'GET /reports/inbound': [200, [{ key: '2026-12-25', totalQuantity: 8, movementCount: 2 }]],
  })
  const { data, period } = loaded(await open('/reports/inbound?warehouseId=w1'))
  expect(period).toEqual({ from: '2026-11-27', to: '2026-12-26' })
  expect(data.byDay).toHaveLength(30)
  expect(data.byDay.slice(-2)).toEqual([
    { key: '2026-12-25', totalQuantity: 8, movementCount: 2 },
    { key: '2026-12-26', totalQuantity: 0, movementCount: 0 },
  ])
  const queries = calls.filter(({ key }) => key === 'GET /reports/inbound').map(({ query }) => Object.fromEntries(query))
  expect(queries).toEqual(
    ['DAY', 'WAREHOUSE', 'PRODUCT'].map((groupBy) => ({ ...period, warehouseId: 'w1', groupBy })),
  )
})

test('generating a daily report opens that day', async () => {
  const calls = stubApi({
    'GET /reports/daily-inbound': [200, pageOf([])],
    'POST /reports/daily-inbound': [200, []],
  })
  const router = await open('/reports/daily-inbound?page=3')
  const formData = new FormData()
  formData.set('reportDate', '2026-12-24')
  await router.navigate('/reports/daily-inbound?page=3', { formMethod: 'post', formData })
  expect(router.state.location.search).toBe('?date=2026-12-24')
  expect(calls.find(({ key }) => key === 'POST /reports/daily-inbound')?.query.get('date')).toBe('2026-12-24')
})

test('an export keeps the filters and shows why it was refused', async () => {
  const calls = stubApi({ 'GET /stock-movements/export': [400, { message: 'Choose a shorter period' }] })
  expect(loaded(await open('/reports/movements/export?from=2026-12-01'))).toEqual({ error: 'Choose a shorter period' })
  expect(calls[0].query.get('from')).toBe('2026-12-01')
})

test.each([
  ['2026-12-02', '2026-12-01', 'Must not be before From'],
  ['2025-01-01', '2026-01-02', 'Choose at most 366 days'],
  ['2025-01-01', '2026-01-01', undefined],
])('a period from %s to %s gives %s', (from, to, message) => {
  expect(checkPeriod({ from, to }).to).toBe(message)
})

test('figures without a value show a dash', () => {
  expect([leadTime(null), leadTime(15), leadTime(72)]).toEqual(['—', '15.0 hours', '3.0 days'])
  expect([share(0, 0), share(1, 3)]).toEqual(['—', '33.3%'])
})
