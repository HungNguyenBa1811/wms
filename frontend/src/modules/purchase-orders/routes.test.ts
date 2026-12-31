import { createMemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { setToken } from '~/shared/token'
import { fresh, makeToken, stubApi, stubStorage, type Reply } from '~/test/browser'
import { orderRoutes } from './routes'

const pending = {
  id: 'o1',
  supplierId: 's1',
  warehouseId: 'w1',
  status: 'PENDING',
  receiptOverdue: false,
  lastError: null,
  items: [
    { id: 'i1', productId: 'p1', quantity: 10, unitCost: 1.5 },
    { id: 'i2', productId: 'p2', quantity: 5, unitCost: 0 },
  ],
}
const receiving = { ...pending, status: 'RECEIVING' }
const overdue = { ...receiving, receiptOverdue: true }
const received = { ...pending, status: 'RECEIVED' }

async function open(path: string) {
  const router = createMemoryRouter(orderRoutes.map(fresh), { initialEntries: ['/purchase-orders/o9', path] })
  await vi.waitFor(() => expect(router.state.initialized).toBe(true))
  return router
}

type Router = Awaited<ReturnType<typeof open>>

async function submit(router: Router, fields: [string, string][]) {
  const formData = new FormData()
  for (const [name, value] of fields) formData.append(name, value)
  await router.navigate(router.state.location.pathname + router.state.location.search, { formMethod: 'post', formData })
}

const result = (router: Router) => Object.values(router.state.actionData ?? {})[0]
const place = ({ state }: Router) => state.location.pathname + state.location.search
const posts = (calls: ReturnType<typeof stubApi>) => calls.filter(({ key }) => key.startsWith('POST'))

const line = (key: string, productId: string, quantity: string, unitCost: string): [string, string][] => [
  ['line', key],
  [`items[${key}].productId`, productId],
  [`items[${key}].quantity`, quantity],
  [`items[${key}].unitCost`, unitCost],
]
const lot = (productId: string, lotNumber: string, expiryDate = ''): [string, string][] => [
  ['line', productId],
  [`items[${productId}].lotNumber`, lotNumber],
  [`items[${productId}].expiryDate`, expiryDate],
]
const header: [string, string][] = [['supplierId', 's1'], ['warehouseId', 'w1']]
const lots = [...lot('p1', ' lot-1 ', '2027-01-31'), ...lot('p2', 'LOT-2')]

beforeEach(() => {
  stubStorage()
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 11, 28, 9) })
  setToken(makeToken({ role: 'MANAGER' }))
})
afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

test('creates an order and opens it with the filters of the list', async () => {
  const calls = stubApi({ 'POST /purchase-orders': [200, pending], 'GET /purchase-orders/o1': [200, pending] })
  const router = await open('/purchase-orders/new?status=PENDING')
  await submit(router, [...header, ...line('0', 'p1', '10', '1.50'), ...line('3', 'p2', '5', '0')])
  expect(posts(calls)[0].body).toEqual({
    supplierId: 's1',
    warehouseId: 'w1',
    items: [
      { productId: 'p1', quantity: 10, unitCost: 1.5 },
      { productId: 'p2', quantity: 5, unitCost: 0 },
    ],
  })
  expect(place(router)).toBe('/purchase-orders/o1?status=PENDING')
})

test('sends the key of the form each time it is saved', async () => {
  const calls = stubApi({ 'POST /purchase-orders': [503, { message: 'Purchasing service is unavailable' }] })
  const router = await open('/purchase-orders/new')
  const fields: [string, string][] = [['requestKey', 'k1'], ...header, ...line('0', 'p1', '1', '1')]
  await submit(router, fields)
  await submit(router, fields)
  expect(posts(calls).map(({ headers }) => headers.get('Idempotency-Key'))).toEqual(['k1', 'k1'])
})

test('checks every line before sending an order', async () => {
  const calls = stubApi({})
  const router = await open('/purchase-orders/new')
  await submit(router, [
    ['supplierId', ''],
    ['warehouseId', 'w1'],
    ...line('0', 'p1', '0', '-1'),
    ...line('2', 'p1', '1.5', '1.555'),
    ...line('4', '', '3000000000', ''),
  ])
  expect(result(router).fields).toEqual({
    supplierId: 'Supplier is required',
    'items[0].quantity': 'Enter a whole number above 0',
    'items[0].unitCost': 'Enter a number such as 15.50',
    'items[2].productId': 'This product is already in another line',
    'items[2].quantity': 'Enter a whole number above 0',
    'items[2].unitCost': 'Use at most 13 digits and 2 decimals',
    'items[4].productId': 'Product is required',
    'items[4].quantity': 'Enter at most 2,147,483,647',
    'items[4].unitCost': 'Unit cost is required',
  })
  expect(posts(calls)).toEqual([])
})

test('puts a server error on the line it belongs to after another line was removed', async () => {
  stubApi({
    'POST /purchase-orders': [400, { message: 'Validation failed', detail: ['items[1].quantity: Too many'] }],
  })
  const router = await open('/purchase-orders/new')
  await submit(router, [...header, ...line('1', 'p1', '1', '1'), ...line('4', 'p2', '2', '1')])
  expect(result(router)).toEqual({
    message: 'Check the highlighted fields.',
    fields: { 'items[4].quantity': 'Too many' },
  })
})

test.each<[string, Reply, string]>([
  ['a missing record', [404, { message: 'Product not found with id: p1' }], 'Product not found with id: p1'],
  ['no permission', [403, { message: 'No access' }], 'No access'],
  [
    'an unknown outcome',
    [503, { message: 'Catalog service is unavailable' }],
    'Catalog service is unavailable The order may have been created. Sending the same form again is safe, because it creates only one order.',
  ],
])('explains %s when creating an order', async (_, reply, message) => {
  stubApi({ 'POST /purchase-orders': reply })
  const router = await open('/purchase-orders/new')
  await submit(router, [...header, ...line('0', 'p1', '1', '1')])
  expect(result(router)).toEqual({ message, fields: {} })
})

test('adds a product to a pending order', async () => {
  const calls = stubApi({ 'GET /purchase-orders/o1': [200, pending], 'POST /purchase-orders/o1/items': [200, pending] })
  const router = await open('/purchase-orders/o1/add-product?page=2')
  await submit(router, line('0', 'p3', '7', '2.25'))
  expect(posts(calls)[0].body).toEqual({ productId: 'p3', quantity: 7, unitCost: 2.25 })
  expect(place(router)).toBe('/purchase-orders/o1?page=2')
})

test.each([
  [{ message: 'Product already exists in this purchase order' }, 'Product already exists in this purchase order', {}],
  [
    { message: 'Validation failed', detail: ['quantity: Too many'] },
    'Check the highlighted fields.',
    { 'items[0].quantity': 'Too many' },
  ],
])('keeps the form when a product is rejected', async (body, message, fields) => {
  stubApi({ 'GET /purchase-orders/o1': [200, pending], 'POST /purchase-orders/o1/items': [400, body] })
  const router = await open('/purchase-orders/o1/add-product')
  await submit(router, line('0', 'p1', '7', '2'))
  expect(result(router)).toEqual({ message, fields })
})

test('receives every line with its lot, and going back skips the form', async () => {
  const replies: Record<string, Reply> = {
    'GET /purchase-orders/o1': [200, pending],
    'POST /purchase-orders/o1/receive': [202, receiving],
  }
  const calls = stubApi(replies)
  const router = await open('/purchase-orders/o1/receive')
  replies['GET /purchase-orders/o1'] = [200, receiving]
  await submit(router, lots)
  expect(posts(calls)[0].body).toEqual({
    items: [
      { productId: 'p1', lotNumber: 'lot-1', expiryDate: '2027-01-31' },
      { productId: 'p2', lotNumber: 'LOT-2', expiryDate: null },
    ],
  })
  expect(place(router)).toBe('/purchase-orders/o1')
  await router.navigate(-1)
  await vi.waitFor(() => expect(place(router)).toBe('/purchase-orders/o9'))
})

test('checks lots before sending a receipt', async () => {
  const calls = stubApi({ 'GET /purchase-orders/o1': [200, pending] })
  const router = await open('/purchase-orders/o1/receive')
  await submit(router, [...lot('p1', ' ', '2026-12-27'), ...lot('p2', 'x'.repeat(101), '2026-12-28')])
  expect(result(router).fields).toEqual({
    'items[p1].lotNumber': 'Lot number is required',
    'items[p1].expiryDate': 'Expiry date must not be in the past',
    'items[p2].lotNumber': 'Lot number must be at most 100 characters',
  })
  expect(posts(calls)).toEqual([])
})

test('a receipt without an answer leads to the order, where it can be followed', async () => {
  const replies: Record<string, Reply> = {
    'GET /purchase-orders/o1': [200, pending],
    'POST /purchase-orders/o1/receive': [503, { message: 'Inventory service is unavailable' }],
  }
  const calls = stubApi(replies)
  const router = await open('/purchase-orders/o1/receive')
  replies['GET /purchase-orders/o1'] = [200, receiving]
  await submit(router, lots)
  await vi.waitFor(() => expect(place(router)).toBe('/purchase-orders/o1'))
  expect(posts(calls)).toHaveLength(1)
})

test('a receipt that never arrived keeps the form and says that it can be sent again', async () => {
  stubApi({
    'GET /purchase-orders/o1': [200, pending],
    'POST /purchase-orders/o1/receive': [502, { message: 'Bad gateway' }],
  })
  const router = await open('/purchase-orders/o1/receive')
  await submit(router, lots)
  expect(place(router)).toBe('/purchase-orders/o1/receive')
  expect(result(router).message).toContain('Sending it again is safe')
})

test('hides the form while the state of the order cannot be read', async () => {
  const replies: Record<string, Reply> = {
    'GET /purchase-orders/o1': [200, pending],
    'POST /purchase-orders/o1/receive': [503, {}],
  }
  stubApi(replies)
  const router = await open('/purchase-orders/o1/receive')
  replies['GET /purchase-orders/o1'] = [503, {}]
  await submit(router, lots)
  expect(Object.values(router.state.errors!)[0]).toMatchObject({ status: 503 })
})

test.each(['receive', 'add-product'])('the %s form of an order that is not pending leads to the order', async (form) => {
  stubApi({ 'GET /purchase-orders/o1': [200, received] })
  const router = await open(`/purchase-orders/o1/${form}?page=1`)
  expect(place(router)).toBe('/purchase-orders/o1?page=1')
})

test.each([
  ['reconcile', received, 'Inventory confirmed the receipt.'],
  ['reconcile', pending, 'Inventory has no record of this receipt'],
])('%s reports the new state of the order', async (intent, order, text) => {
  const calls = stubApi({
    'GET /purchase-orders/o1': [200, overdue],
    [`POST /purchase-orders/o1/receive/${intent}`]: [200, order],
  })
  const router = await open('/purchase-orders/o1')
  await submit(router, [['intent', intent]])
  expect(posts(calls)).toEqual([expect.objectContaining({ body: undefined })])
  expect(result(router).saved).toContain(text)
})

test('sending a receipt again waits for the answer once more', async () => {
  const replies: Record<string, Reply> = {
    'GET /purchase-orders/o1': [200, overdue],
    'POST /purchase-orders/o1/receive/retry': [202, receiving],
  }
  stubApi(replies)
  const router = await open('/purchase-orders/o1')
  replies['GET /purchase-orders/o1'] = [200, receiving]
  await submit(router, [['intent', 'retry']])
  expect(result(router)).toEqual({})
  expect(Object.values(router.state.loaderData)[0].order).toEqual(receiving)
})

test('shows why another user cannot send a receipt again', async () => {
  const message = 'Only the original receiver can retry this receipt'
  stubApi({
    'GET /purchase-orders/o1': [200, overdue],
    'POST /purchase-orders/o1/receive/retry': [409, { message }],
  })
  const router = await open('/purchase-orders/o1')
  await submit(router, [['intent', 'retry']])
  expect(result(router)).toEqual({ failure: { message, fields: {} } })
})

test.each([
  ['WAREHOUSE_STAFF', '/purchase-orders/new'],
  ['WAREHOUSE_STAFF', '/purchase-orders/o1/add-product'],
  ['PURCHASING_STAFF', '/purchase-orders/o1/receive'],
])('%s cannot open or submit %s', async (role, path) => {
  setToken(makeToken({ role }))
  const calls = stubApi({})
  const router = await open(path)
  expect(Object.values(router.state.errors ?? {})).toMatchObject([{ status: 403 }])
  await submit(router, [])
  expect(Object.values(router.state.errors ?? {})).toMatchObject([{ status: 403 }])
  expect(calls).toEqual([])
})
