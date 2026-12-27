import { api } from '~/shared/api'
import { clearToken, readClaims, setToken } from '~/shared/token'
import type { Session } from './types'

export async function signIn(credentials: FormData) {
  const { accessToken } = await api<{ accessToken: string }>('/auth/login', {
    authenticated: false,
    method: 'POST',
    body: JSON.stringify(Object.fromEntries(credentials)),
  })
  setToken(accessToken)
}

export function signOut() {
  clearToken()
}

// For navigation only, the server verifies the signature and the role
export function getSession(): Session | null {
  const { sub, role, exp } = readClaims()
  if (!sub || !role || !exp || !(exp * 1000 > Date.now())) return null
  return { username: sub, role: role as Session['role'], expiresAt: new Date(exp * 1000).toISOString() }
}

export const isAdmin = () => getSession()?.role === 'ADMIN'
