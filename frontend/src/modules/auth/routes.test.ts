import { createMemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { getToken, setToken } from '~/shared/api'
import { makeToken, stubFetch, stubStorage } from '~/test/browser'
import { accountRoute, changePasswordRoute, createStaffRoute, loginRoute } from './routes'

async function open(path: string) {
  const home = { path: '*', Component: () => null }
  const router = createMemoryRouter([loginRoute, accountRoute, home], { initialEntries: [path] })
  await vi.waitFor(() => expect(router.state.initialized).toBe(true))
  return router
}

async function submit(path: string, fields: Record<string, string>) {
  const router = await open(path)
  const formData = new FormData()
  for (const [name, value] of Object.entries(fields)) formData.set(name, value)
  await router.navigate(path, { formMethod: 'post', formData })
  return router
}

const result = (router: Awaited<ReturnType<typeof open>>) => Object.values(router.state.actionData ?? {})[0]
const sentBody = (fetch: ReturnType<typeof stubFetch>) => JSON.parse(fetch.mock.calls[0][1].body as string)

const passwords = { currentPassword: 'old-password', newPassword: 'new-password', confirmPassword: 'new-password' }
const staff = { username: 'binh', email: 'binh@wms.test', password: 'password', confirmPassword: 'password' }

beforeEach(stubStorage)
afterEach(() => vi.unstubAllGlobals())

test.each([
  ['/orders?page=2', '/orders?page=2'],
  ['https://evil.test/x', '/'],
  ['//evil.test', '/'],
  ['/\\evil.test', '/'],
  ['/.//evil.test', '/'],
])('signing in with from=%s opens %s', async (from, target) => {
  stubFetch(200, { accessToken: makeToken() })
  const router = await submit(`/login?${new URLSearchParams({ from })}`, { username: 'a', password: 'b' })
  expect(router.state.location.pathname + router.state.location.search).toBe(target)
  expect(getToken()).not.toBeNull()
})

test('invalid credentials stay on the form', async () => {
  stubFetch(401, { message: 'Invalid username or password' })
  const router = await submit('/login', { username: 'a', password: 'b' })
  expect(router.state.location.pathname).toBe('/login')
  expect(result(router)).toEqual({ message: 'Invalid username or password', fields: {} })
})

test.each([['expired', makeToken({ exp: 1 })], ['malformed', 'nonsense']])(
  'an %s token goes to login',
  async (_name, token) => {
    setToken(token)
    const router = await open(changePasswordRoute.path)
    expect(router.state.location.pathname + router.state.location.search).toBe('/login?from=%2Faccount%2Fpassword')
    expect(getToken()).toBeNull()
  },
)

test('only an admin can open the staff form', async () => {
  setToken(makeToken())
  expect(Object.values((await open(createStaffRoute.path)).state.errors ?? {})).toMatchObject([{ status: 403 }])
  setToken(makeToken({ role: 'ADMIN' }))
  expect((await open(createStaffRoute.path)).state.errors).toBeNull()
})

test('changes the password without sending the confirmation', async () => {
  setToken(makeToken())
  const fetch = stubFetch(204)
  expect(result(await submit(changePasswordRoute.path, passwords))).toEqual({ saved: true })
  expect(fetch.mock.calls[0][0]).toBe('/api/auth/password')
  expect(fetch.mock.calls[0][1].method).toBe('PUT')
  expect(sentBody(fetch)).toEqual({ currentPassword: 'old-password', newPassword: 'new-password' })
})

test('shows an incorrect current password', async () => {
  setToken(makeToken())
  stubFetch(400, { message: 'Current password is incorrect', detail: [] })
  expect(result(await submit(changePasswordRoute.path, passwords))).toEqual({
    failure: { message: 'Current password is incorrect', fields: {} },
  })
})

test('counts the password limit in bytes and does not send an invalid form', async () => {
  setToken(makeToken())
  const fetch = stubFetch(204)
  const long = 'ắ'.repeat(25)
  const router = await submit(changePasswordRoute.path, { ...passwords, newPassword: long, confirmPassword: 'other' })
  expect(result(router).failure.fields).toEqual({
    newPassword: expect.stringContaining('too long'),
    confirmPassword: 'Passwords do not match',
  })
  expect(fetch).not.toHaveBeenCalled()
})

test('creates a staff account and keeps the admin signed in', async () => {
  const token = makeToken({ role: 'ADMIN' })
  setToken(token)
  const user = { id: 'u2', username: 'binh', email: 'binh@wms.test', role: 'STAFF' }
  const fetch = stubFetch(201, user)
  expect(result(await submit(createStaffRoute.path, staff))).toEqual({ saved: user })
  expect(sentBody(fetch)).toEqual({ username: 'binh', email: 'binh@wms.test', password: 'password' })
  expect(getToken()).toBe(token)
})

test('maps server validation to fields and shows duplicates', async () => {
  setToken(makeToken({ role: 'ADMIN' }))
  stubFetch(400, { message: 'Validation failed', detail: ['email: Email is invalid'] })
  expect(result(await submit(createStaffRoute.path, staff)).failure.fields).toEqual({ email: 'Email is invalid' })
  stubFetch(409, { message: 'Username already exists: binh', detail: [] })
  expect(result(await submit(createStaffRoute.path, staff)).failure.message).toBe('Username already exists: binh')
})

test('warns when the result of a write is unknown', async () => {
  setToken(makeToken({ role: 'ADMIN' }))
  stubFetch(503, { message: 'Downstream service is unavailable', detail: [] })
  expect(result(await submit(createStaffRoute.path, staff)).failure.message).toContain('may have been created')
})
