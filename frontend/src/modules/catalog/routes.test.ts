import { createMemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { setToken } from '~/shared/token'
import { fresh, makeToken, pageOf, stubApi, stubStorage, type Reply } from '~/test/browser'
import { catalogRoute } from './routes'

const mouse = { id: 'p1', productCode: 'SEED-001', name: 'Mouse', description: null, price: 15.5, categoryId: 'c1' }

async function open(path: string) {
  const router = createMemoryRouter([fresh(catalogRoute), { path: '*', Component: () => null }], { initialEntries: [path] })
  await vi.waitFor(() => expect(router.state.initialized).toBe(true))
  return router
}

type Router = Awaited<ReturnType<typeof open>>

async function submit(router: Router, method: 'post' | 'delete', fields: Record<string, string> = {}) {
  const formData = new FormData()
  for (const [name, value] of Object.entries(fields)) formData.set(name, value)
  await router.navigate(null, { formMethod: method, formData })
}

const data = (router: Router) => Object.values(router.state.loaderData).at(-1)
const failure = (router: Router) => Object.values(router.state.actionData ?? {})[0]
const address = (router: Router) => router.state.location.pathname + router.state.location.search

beforeEach(() => {
  stubStorage()
  setToken(makeToken({ role: 'ADMIN' }))
  vi.stubGlobal('location', new URL('http://app/catalog/products/new'))
})
afterEach(() => vi.unstubAllGlobals())

test('lists products and looks up each category once', async () => {
  const calls = stubApi({
    'GET /products': [200, pageOf([mouse, { ...mouse, id: 'p2' }, { ...mouse, id: 'p3', categoryId: 'c2' }])],
    'GET /categories/c1': [200, { id: 'c1', name: 'Electronics' }],
    'GET /categories/c2': [503, { message: 'Downstream service is unavailable' }],
  })
  const router = await open('/catalog/products?name=mo&sort=price,asc&sort=id,asc')
  expect(calls[0].query.getAll('sort')).toEqual(['price,asc', 'id,asc'])
  expect(calls.map((call) => call.key).sort()).toEqual(['GET /categories/c1', 'GET /categories/c2', 'GET /products'])
  expect(data(router)).toMatchObject({ canEdit: true, names: { c1: 'Electronics', c2: 'c2' } })
})

test('moves to the last page when the requested one no longer exists', async () => {
  let requests = 0
  stubApi({})
  vi.stubGlobal('fetch', async () => Response.json(requests++ === 0 ? pageOf([], 3, 2) : pageOf([mouse], 1, 2)))
  expect(address(await open('/catalog/suppliers?name=a&page=3'))).toBe('/catalog/suppliers?name=a&page=1')
})

test('creates a product with a numeric price and without blank fields', async () => {
  const calls = stubApi({
    'POST /products': [200, mouse],
    'GET /products/p1': [200, mouse],
    'GET /categories/c1': [200, { id: 'c1', name: 'Electronics' }],
  })
  const router = await open('/catalog/products/new?page=2')
  await submit(router, 'post', { productCode: ' SEED-001 ', name: 'Mouse', categoryId: 'c1', price: '15.50', description: '' })
  expect(calls[0].body).toEqual({ productCode: 'SEED-001', name: 'Mouse', categoryId: 'c1', price: 15.5 })
  expect(address(router)).toBe('/catalog/products/p1?page=2')
})

test.each([
  ['0', 'greater than 0'],
  ['1.234', '2 decimals'],
  ['12345678901234', '13 digits'],
  ['1e3', 'Enter a number'],
  ['', 'required'],
])('rejects the price %j before sending', async (price, message) => {
  const calls = stubApi({})
  const router = await open('/catalog/products/new')
  await submit(router, 'post', { productCode: 'A', name: 'A', categoryId: 'c1', price })
  expect(failure(router).fields).toEqual({ price: expect.stringContaining(message) })
  expect(calls).toEqual([])
})

const supplier = { id: 's1', name: 'Acme', phone: '0901234567', email: 'a@acme.test', address: 'Hanoi' }

test('an update can clear an email but not a saved phone', async () => {
  const calls = stubApi({ 'GET /suppliers/s1': [200, supplier], 'PUT /suppliers/s1': [200, supplier] })
  const router = await open('/catalog/suppliers/s1/edit')
  await submit(router, 'post', { name: 'Acme', phone: '', 'saved.phone': '0901234567' })
  expect(failure(router).fields.phone).toContain('not removed')

  await submit(router, 'post', { name: 'Acme', phone: '', 'saved.phone': '', email: '', address: 'Hue' })
  expect(calls.find((call) => call.key.startsWith('PUT'))?.body).toEqual({ name: 'Acme', email: '', address: 'Hue' })
})

test('an update cannot blank a required field', async () => {
  const calls = stubApi({ 'GET /suppliers/s1': [200, supplier] })
  const router = await open('/catalog/suppliers/s1/edit')
  await submit(router, 'post', { name: '  ' })
  expect(failure(router).fields).toEqual({ name: 'Name is required' })
  expect(calls.some((call) => call.key.startsWith('PUT'))).toBe(false)
})

test('explains a duplicate', async () => {
  stubApi({ 'POST /categories': [409, { message: 'Category name already exists', detail: [] }] })
  const router = await open('/catalog/categories/new')
  await submit(router, 'post', { name: 'Toys' })
  expect(failure(router).message).toBe('Category name already exists. A deleted record may still be using it.')
})

test('explains a form that was already saved with other data', async () => {
  const calls = stubApi({ 'POST /suppliers': [409, { message: 'Already saved.', code: 'REQUEST_KEY_REUSED' }] })
  const router = await open('/catalog/suppliers/new')
  await submit(router, 'post', { requestKey: 'k1', name: 'ACME' })
  expect(calls[0].headers.get('Idempotency-Key')).toBe('k1')
  expect(calls[0].body).toEqual({ name: 'ACME' })
  expect(failure(router).message).toBe('Already saved.')
})

test('deletes and returns to the filtered list, or shows why it cannot', async () => {
  const category = { id: 'c1', name: 'Toys', description: null }
  const replies: Record<string, Reply> = {
    'GET /categories/c1': [200, category],
    'DELETE /categories/c1': [409, { message: 'Cannot delete category c1: it still has products', detail: [] }],
    'GET /categories': [200, pageOf([])],
  }
  stubApi(replies)
  const router = await open('/catalog/categories/c1?name=To&back=/inventory-lots/l1')
  await submit(router, 'delete')
  expect(failure(router).message).toContain('still has products')
  expect(address(router)).toBe('/catalog/categories/c1?name=To&back=/inventory-lots/l1')

  replies['DELETE /categories/c1'] = [204]
  await submit(router, 'delete')
  expect(address(router)).toBe('/catalog/categories?name=To')
})

test('staff can browse but not open the forms', async () => {
  setToken(makeToken())
  stubApi({ 'GET /warehouses': [200, pageOf([])], 'GET /warehouses/w1': [200, { id: 'w1' }] })
  expect(data(await open('/catalog/warehouses'))).toMatchObject({ canEdit: false })
  for (const path of ['/catalog/warehouses/new', '/catalog/warehouses/w1/edit'])
    expect(Object.values((await open(path)).state.errors ?? {})).toMatchObject([{ status: 403 }])
})

test('purchasing staff can edit suppliers but cannot delete them or edit products', async () => {
  setToken(makeToken({ role: 'PURCHASING_STAFF' }))
  const calls = stubApi({ 'GET /suppliers/s1': [200, { id: 's1' }] })
  const router = await open('/catalog/suppliers/s1')
  expect(data(router)).toMatchObject({ canEdit: true })
  await submit(router, 'delete')
  expect(Object.values(router.state.errors ?? {})).toMatchObject([{ status: 403 }])
  expect(calls.some(({ key }) => key.startsWith('DELETE'))).toBe(false)
  expect(Object.values((await open('/catalog/products/new')).state.errors ?? {})).toMatchObject([{ status: 403 }])
})

test('options are paged, sorted and report a failure without breaking the form', async () => {
  const replies: Record<string, Reply> = { 'GET /categories': [200, pageOf([{ id: 'c1', name: 'Toys' }], 0, 2)] }
  const calls = stubApi(replies)
  const router = await open('/catalog/categories/options?search=to')
  expect(Object.fromEntries(calls[0].query)).toMatchObject({ search: 'to', page: '0', size: '20' })
  expect(data(router)).toEqual({ options: [{ id: 'c1', label: 'Toys' }], page: 0, hasMore: true })

  replies['GET /categories'] = [503, { message: 'Downstream service is unavailable' }]
  expect(data(await open('/catalog/categories/options'))).toMatchObject({
    options: [],
    error: 'Downstream service is unavailable',
  })
})
