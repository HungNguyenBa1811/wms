import { createMemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { getLanguage, setLanguage } from '~/shared/i18n'
import { getToken, setToken } from '~/shared/token'
import { fresh, makeToken, pageOf, stubApi, stubFetch, stubRoot, stubStorage, type Reply } from '~/test/browser'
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
const staff = { role: 'WAREHOUSE_STAFF', username: 'binh', email: 'binh@wms.test', password: 'password', confirmPassword: 'password' }

beforeEach(stubStorage)
afterEach(() => vi.unstubAllGlobals())

test.each([
  ['/orders?page=2', '/orders?page=2'],
  ['https://evil.test/x', '/'],
  ['//evil.test', '/'],
  ['/\\evil.test', '/'],
  ['/.//evil.test', '/'],
])('signing in with from=%s opens %s', async (from, target) => {
  stubRoot()
  stubFetch(200, { accessToken: makeToken() })
  const router = await submit(`/login?${new URLSearchParams({ from })}`, { username: 'a', password: 'b' })
  expect(router.state.location.pathname + router.state.location.search).toBe(target)
  expect(getToken()).not.toBeNull()
})

test('signing in switches to the language of the account', async () => {
  stubRoot()
  localStorage.setItem('wms.settings.an.nguyen', '{"language":"vi"}')
  stubFetch(200, { accessToken: makeToken() })
  await submit('/login', { username: 'a', password: 'b' })
  expect(getLanguage()).toBe('vi')
  setLanguage('en')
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
  const user = { id: 'u2', username: 'binh', email: 'binh@wms.test', role: 'WAREHOUSE_STAFF' }
  const calls = stubApi({ 'POST /auth/register': [201, user], 'GET /auth/staff': [200, pageOf([user])] })
  const router = await submit(createStaffRoute.path, staff)
  expect(result(router)).toEqual({ saved: user })
  expect(Object.values(router.state.loaderData).at(-1)).toMatchObject({ staff: { content: [user] } })
  expect(calls.find(({ key }) => key === 'POST /auth/register')?.body).toEqual({ role: staff.role, username: 'binh', email: 'binh@wms.test', password: 'password' })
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

async function update(fields: Record<string, string>, reply: Reply) {
  setToken(makeToken({ role: 'ADMIN' }))
  vi.stubGlobal('location', { href: 'http://app/account/staff/new' })
  const calls = stubApi({ 'PUT /auth/staff/u2/role': reply, 'PUT /auth/staff/u2/lock': reply, 'PUT /auth/staff/u2/password': reply })
  const router = createMemoryRouter([fresh(accountRoute)], { initialEntries: ['/account/password'] })
  await vi.waitFor(() => expect(router.state.initialized).toBe(true))
  let state: unknown
  router.subscribe(({ fetchers }) => (state = fetchers.get('row')?.data ?? state))
  const formData = new FormData()
  for (const [name, value] of Object.entries(fields)) formData.set(name, value)
  await router.fetch('row', '0', '/account/staff/u2', { formMethod: 'put', formData })
  await vi.waitFor(() => expect(state).toBeDefined())
  return { state, calls }
}

test('locks an account and resets a password', async () => {
  const lock = await update({ locked: 'true' }, [200, {}])
  expect(lock.state).toEqual({ saved: 'Account locked' })
  expect(lock.calls[0]).toMatchObject({ key: 'PUT /auth/staff/u2/lock', body: { locked: true } })

  const reset = await update({ newPassword: 'new-password', confirmNewPassword: 'new-password' }, [204])
  expect(reset.state).toEqual({ saved: 'Password reset' })
  expect(reset.calls[0]).toMatchObject({ key: 'PUT /auth/staff/u2/password', body: { newPassword: 'new-password' } })
})

test('a reset with a different confirmation is not sent', async () => {
  const { state, calls } = await update({ newPassword: 'new-password', confirmNewPassword: 'other' }, [204])
  expect(state).toMatchObject({ failure: { fields: { confirmNewPassword: 'Passwords do not match' } } })
  expect(calls).toEqual([])
})

test('admins filter and change staff roles', async () => {
  setToken(makeToken({ role: 'ADMIN' }))
  const calls = stubApi({ 'GET /auth/staff': [200, pageOf([])] })
  await open(createStaffRoute.path + '?role=WAREHOUSE_STAFF')
  expect(calls[0].query.get('role')).toBe('WAREHOUSE_STAFF')
  const change = await update({ role: 'MANAGER' }, [200, { role: 'MANAGER' }])
  expect(change.calls[0]).toMatchObject({ key: 'PUT /auth/staff/u2/role', body: { role: 'MANAGER' } })
  expect(change.state).toEqual({ saved: 'Role changed' })
})

test('managers cannot administer staff accounts', async () => {
  setToken(makeToken({ role: 'MANAGER' }))
  const calls = stubApi({})
  const router = await submit(createStaffRoute.path, staff)
  expect(Object.values(router.state.errors ?? {})).toMatchObject([{ status: 403 }])
  expect(calls).toEqual([])
})
