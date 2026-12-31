import { data, redirect, type RouteObject } from 'react-router'
import { loginPath } from '~/shared/api'
import { toFormFailure } from '~/shared/forms'
import { t } from '~/shared/i18n'
import { clearToken } from '~/shared/token'
import { changePassword, createStaff } from './account'
import { can, getSession, signIn, type Permission } from './session'
import { loadStaff, updateStaff } from './staff'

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
  loader: requireAuth,
  action: ({ request }) => changePassword(request),
} satisfies RouteObject

export const createStaffRoute = {
  path: '/account/staff/new',
  lazy: { Component: async () => (await import('./CreateStaffPage')).CreateStaffPage },
  loader(args) {
    requirePermission(args, 'accounts')
    return loadStaff(args.request)
  },
  action(args) {
    requirePermission(args, 'accounts')
    return createStaff(args.request)
  },
} satisfies RouteObject

export const staffRoute = {
  path: '/account/staff/:id',
  action(args) {
    requirePermission(args, 'accounts')
    return updateStaff(args.params.id!, args.request)
  },
} satisfies RouteObject

export const accountRoute = {
  path: '/account',
  lazy: { Component: async () => (await import('./AccountLayout')).AccountLayout },
  loader: requireAuth,
  children: [
    { index: true, loader: () => redirect(changePasswordRoute.path) },
    changePasswordRoute,
    createStaffRoute,
    staffRoute,
  ],
} satisfies RouteObject

export const accountLinks = () => [
  { to: changePasswordRoute.path, label: t('auth.changePassword') },
  ...(can('accounts') ? [{ to: createStaffRoute.path, label: t('staff.title') }] : []),
]

export function requireAuth({ request }: { request: Request }) {
  const session = getSession()
  if (session) return session
  clearToken()
  throw redirect(loginPath(request.url))
}

export function requirePermission(args: { request: Request }, permission: Permission) {
  const session = requireAuth(args)
  if (!can(permission, session)) throw data(null, { status: 403 })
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
