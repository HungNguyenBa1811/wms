import { api, clearToken, getToken, setToken } from '~/shared/api'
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
  try {
    const payload = getToken()!.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const bytes = Uint8Array.from(atob(payload), (char) => char.charCodeAt(0))
    const { sub, role, exp } = JSON.parse(new TextDecoder().decode(bytes))
    if (!sub || !role || !(exp * 1000 > Date.now())) return null
    return { username: sub, role, expiresAt: new Date(exp * 1000).toISOString() }
  } catch {
    return null
  }
}

export const isAdmin = () => getSession()?.role === 'ADMIN'
