import { createMemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { inventoryLotRoute, inventoryLotsRoute } from '~/modules/inventory'
import { purchaseOrderRoute, purchaseOrdersRoute } from '~/modules/purchase-orders'
import { setToken } from '~/shared/token'
import { fresh, makeToken, pageOf, stubApi, stubStorage } from '~/test/browser'
import { dashboardRoute } from './routes'

async function load(path: string) {
  const routes = [dashboardRoute, purchaseOrdersRoute, purchaseOrderRoute, inventoryLotsRoute, inventoryLotRoute].map(fresh)
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  await vi.waitFor(() => expect(router.state.initialized).toBe(true))
  return Object.values(router.state.loaderData)[0]
}

beforeEach(() => {
  stubStorage()
  setToken(makeToken())
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 26, 9) })
})
afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

const order = { id: 'o1', supplierId: 's1', warehouseId: 'w1', items: [{ productId: 'p1' }, { productId: 'p2' }] }
const lot = { id: 'l1', productId: 'p1', warehouseId: 'w1', lotNumber: 'A' }
const mouse = { id: 'p1', productCode: 'SEED-001', name: 'Mouse' }

test('the dashboard keeps stock figures when purchasing is down', async () => {
  const calls = stubApi({
    'GET /purchase-orders': [503, { message: 'Purchasing service is unavailable' }],
    'GET /inventory-lots': [200, pageOf([lot])],
    'GET /stock-movements': [200, pageOf([])],
    'GET /products/p1': [200, mouse],
    'GET /reports/inbound': [200, [{ key: '2026-12-26', totalQuantity: 8, movementCount: 1 }]],
    'GET /reports/expiry': [503, { message: 'Report is unavailable' }],
  })
  const data = await load('/dashboard')
  expect(data.inbound.rows).toHaveLength(30)
  expect(data.inbound.rows.at(-1)).toMatchObject({ totalQuantity: 8 })
  expect(data).toMatchObject({
    pending: { total: null, error: 'Purchasing service is unavailable' },
    dueSoon: { total: 1, rows: [lot] },
    stockExpiry: { rows: [], error: 'Report is unavailable' },
    names: { p1: 'Mouse (SEED-001)' },
  })
  const cutoffs = calls.filter(({ key }) => key === 'GET /inventory-lots').map(({ query }) => query.get('expiryBefore'))
  expect(cutoffs).toEqual(['2026-12-26', '2027-01-26'])
})

test('an order shows names, and the ID of a product that no longer exists', async () => {
  stubApi({
    'GET /purchase-orders/o1': [200, order],
    'GET /suppliers/s1': [200, { id: 's1', name: 'ACME' }],
    'GET /warehouses/w1': [200, { id: 'w1', warehouseCode: 'WH-001', name: 'Main' }],
    'GET /products/p1': [200, mouse],
  })
  expect(await load('/purchase-orders/o1?status=PENDING&page=2')).toEqual({
    order,
    names: { s1: 'ACME', w1: 'Main (WH-001)', p1: 'Mouse (SEED-001)', p2: 'p2' },
  })
})

test('lists name the records they show and the ones they are filtered by', async () => {
  const calls = stubApi({
    'GET /purchase-orders': [200, pageOf([])],
    'GET /inventory-lots': [200, pageOf([lot])],
    'GET /suppliers/s1': [200, { id: 's1', name: 'ACME' }],
    'GET /warehouses/w1': [200, { id: 'w1', warehouseCode: 'WH-001', name: 'Main' }],
    'GET /products/p1': [200, mouse],
  })
  expect((await load('/purchase-orders?supplierId=s1&from=2026-12-01')).names).toEqual({ s1: 'ACME' })
  expect(calls[0].query.get('from')).toBe('2026-12-01')
  expect((await load('/inventory-lots')).names).toEqual({ p1: 'Mouse (SEED-001)', w1: 'Main (WH-001)' })
})

test('a lot loads its own movements and ignores the filters of the list', async () => {
  const calls = stubApi({
    'GET /inventory-lots/l1': [200, lot],
    'GET /stock-movements': [200, pageOf([{ id: 'm1' }])],
  })
  expect(await load('/inventory-lots/l1?expiryBefore=2026-12-26&page=3')).toMatchObject({ lot, movements: { totalElements: 1 } })
  expect(Object.fromEntries(calls.find(({ key }) => key === 'GET /stock-movements')!.query)).toEqual({ lotId: 'l1', size: '50' })
})
