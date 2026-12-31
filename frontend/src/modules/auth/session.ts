import { api } from '~/shared/api'
import { applySettings } from '~/shared/settings'
import { clearToken, readClaims, setToken } from '~/shared/token'
import { staffRoles, type Role, type Session } from './types'

export async function signIn(credentials: FormData) {
  const { accessToken } = await api<{ accessToken: string }>('/auth/login', {
    authenticated: false,
    method: 'POST',
    body: JSON.stringify(Object.fromEntries(credentials)),
  })
  setToken(accessToken)
  // Before the next page loads, because its requests already need the language of this account
  applySettings()
}

export function signOut() {
  clearToken()
}

// For navigation only, the server verifies the signature and the role
export function getSession(): Session | null {
  const { sub, role, exp } = readClaims()
  if (!sub || !isRole(role) || !exp || !(exp * 1000 > Date.now())) return null
  return { username: sub, role, expiresAt: new Date(exp * 1000).toISOString() }
}

function isRole(value: unknown): value is Role {
  return value === 'ADMIN' || staffRoles.some((role) => value === role)
}

const permissions = {
  accounts: ['ADMIN'],
  manage: ['ADMIN', 'MANAGER'],
  purchase: ['ADMIN', 'MANAGER', 'PURCHASING_STAFF'],
  receive: ['ADMIN', 'MANAGER', 'WAREHOUSE_STAFF'],
} satisfies Record<string, Role[]>

export type Permission = keyof typeof permissions

export function can(permission: Permission, session = getSession()) {
  return !!session && permissions[permission].some((role) => role === session.role)
}
