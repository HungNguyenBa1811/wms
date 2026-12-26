import { data, redirect, type RouteObject } from 'react-router'
import { clearToken, loginPath } from '~/shared/api'
import { toFormFailure } from '~/shared/forms'
import { changePassword, createStaff } from './account'
import { getSession, signIn } from './session'

export const loginRoute = {
  path: '/login',
  lazy: { Component: async () => (await import('./LoginPage')).LoginPage },
  async action({ request }) {
    try {
      await signIn(await request.formData())
    } catch (error) {
      return toFormFailure(error)
    }
    return redirect(returnPath(request.url))
  },
} satisfies RouteObject

export const changePasswordRoute = {
  path: '/account/password',
  lazy: { Component: async () => (await import('./ChangePasswordPage')).ChangePasswordPage },
  action: ({ request }) => changePassword(request),
} satisfies RouteObject

export const createStaffRoute = {
  path: '/account/staff/new',
  lazy: { Component: async () => (await import('./CreateStaffPage')).CreateStaffPage },
  loader: requireAdmin,
  action: ({ request }) => createStaff(request),
} satisfies RouteObject

export const accountRoute = {
  path: '/account',
  lazy: { Component: async () => (await import('./AccountLayout')).AccountLayout },
  loader: requireAuth,
  children: [
    { index: true, loader: () => redirect(changePasswordRoute.path) },
    changePasswordRoute,
    createStaffRoute,
  ],
} satisfies RouteObject

export function requireAuth({ request }: { request: Request }) {
  const session = getSession()
  if (session) return session
  clearToken()
  throw redirect(loginPath(request.url))
}

export function requireAdmin(args: { request: Request }) {
  const session = requireAuth(args)
  if (session.role !== 'ADMIN') throw data(null, { status: 403 })
  return session
}

function returnPath(loginUrl: string) {
  const { origin, searchParams } = new URL(loginUrl)
  const from = searchParams.get('from') ?? '/'
  if (!URL.canParse(from, origin)) return '/'
  const target = new URL(from, origin)
  // "//host" is another site, not a path
  if (target.origin !== origin || target.pathname.startsWith('//')) return '/'
  return target.pathname + target.search
}
