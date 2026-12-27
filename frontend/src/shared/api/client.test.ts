import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { makeToken, pageOf, stubFetch, stubStorage } from '~/test/browser'
import { setLanguage } from '~/shared/i18n'
import { getToken, setToken } from '~/shared/token'
import { api, loadPage } from './client'
import { ApiError } from './errors'

const failure = (promise: Promise<unknown>) => promise.then(() => expect.unreachable(), (error) => error)

beforeEach(() => {
  stubStorage()
  setToken('token')
})
afterEach(() => vi.unstubAllGlobals())

test('sends the token and JSON body', async () => {
  const fetch = stubFetch(200, { id: 1 })
  await expect(api('/things', { method: 'POST', body: '{}' })).resolves.toEqual({ id: 1 })
  const [url, init] = fetch.mock.calls[0]
  const headers = init.headers as Headers
  expect(url).toBe('/api/things')
  expect(headers.get('Authorization')).toBe('Bearer token')
  expect(headers.get('Content-Type')).toBe('application/json')
})

test('asks for messages in the chosen language', async () => {
  const fetch = stubFetch(200, {})
  await api('/things')
  setLanguage('vi')
  await api('/things')
  setLanguage('en')
  expect(fetch.mock.calls.map(([, init]) => (init.headers as Headers).get('Accept-Language'))).toEqual(['en', 'vi'])
})

test('returns nothing for 204', async () => {
  stubFetch(204)
  await expect(api('/things')).resolves.toBeUndefined()
})

test.each([['<html></html>'], ['']])('rejects an unreadable 200 body %j', async (body) => {
  stubFetch(200, body)
  const error = await failure(api('/things'))
  expect(error).toBeInstanceOf(ApiError)
  expect(error).toMatchObject({ status: 200, outcomeUnknown: true })
})

test.each([
  [400, { message: 'Validation failed', detail: ['email: Email is invalid'] }],
  [403, { message: 'You do not have permission to access this resource', detail: [] }],
  [409, { message: 'Lot expiry mismatch', detail: [], code: 'LOT_EXPIRY_MISMATCH', data: { lotNumber: 'L1' } }],
])('keeps the details of a %i', async (status, body) => {
  stubFetch(status, body)
  const error = await failure(api('/things'))
  expect(error).toMatchObject({ status, outcomeUnknown: false, ...body })
  expect(getToken()).toBe('token')
})

test('handles a gateway error without JSON', async () => {
  stubFetch(502, 'Bad gateway')
  expect(await failure(api('/things'))).toMatchObject({
    status: 502,
    message: 'Request failed (HTTP 502)',
    detail: [],
    outcomeUnknown: true,
  })
})

test('a 401 clears the token and remembers the page with its filters', async () => {
  stubFetch(401, {})
  const response = await failure(loadPage('/things', new Request('http://app/things?page=2&sort=a&sort=b')))
  expect(getToken()).toBeNull()
  expect(new URL(response.headers.get('Location'), 'http://app').searchParams.get('from')).toBe(
    '/things?page=2&sort=a&sort=b',
  )
})

test('a failed login keeps the server message', async () => {
  stubFetch(401, { message: 'Invalid username or password' })
  expect(await failure(api('/auth/login', { authenticated: false }))).toMatchObject({
    status: 401,
    message: 'Invalid username or password',
  })
})

test('reports an offline request but lets a cancelled one through', async () => {
  vi.stubGlobal('fetch', async () => {
    throw new TypeError('Failed to fetch')
  })
  expect(await failure(api('/things'))).toMatchObject({ status: 0, outcomeUnknown: true })
  expect(await failure(api('/things', { signal: AbortSignal.abort() }))).toBeInstanceOf(TypeError)
})

test('asks for the chosen number of rows and leaves a page that no longer exists', async () => {
  setToken(makeToken({ sub: 'an' }))
  localStorage.setItem('wms.settings.an', '{"pageSize":50}')
  const fetch = stubFetch(200, pageOf([], 3, 2))
  const response = await failure(loadPage('/things', new Request('http://app/things?name=a&page=3')))
  expect(fetch.mock.calls[0][0]).toBe('/api/things?name=a&page=3&size=50')
  expect(response.headers.get('Location')).toBe('/things?name=a&page=1')
})
