import { redirect } from 'react-router'
import type { Page } from './types'

const TOKEN_KEY = 'wms.token'

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (token: string) => localStorage.setItem(TOKEN_KEY, token)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

type ApiOptions = RequestInit & { authenticated?: boolean }

export async function api<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const { authenticated = true, ...init } = options
  const headers = new Headers(init.headers)
  const token = authenticated ? getToken() : null
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (init.body) headers.set('Content-Type', 'application/json')

  const response = await fetch(`/api${path}`, { ...init, headers })
  if (response.status === 401 && authenticated) {
    clearToken()
    throw redirect('/login')
  }
  const body = await response.json().catch(() => null)
  if (!response.ok) throw new Error(body?.message ?? `Request failed (HTTP ${response.status})`)
  return body as T
}

export function loadPage<T>(path: string, request: Request) {
  return api<Page<T>>(path + new URL(request.url).search, { signal: request.signal })
}
