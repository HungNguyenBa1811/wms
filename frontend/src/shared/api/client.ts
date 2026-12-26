import { redirect } from 'react-router'
import { ApiError, type ErrorBody } from './errors'
import type { Page } from './types'

const TOKEN_KEY = 'wms.token'

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (token: string) => localStorage.setItem(TOKEN_KEY, token)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

type ApiOptions = RequestInit & { authenticated?: boolean; returnTo?: string }

export function loginPath(returnTo?: string) {
  if (!returnTo) return '/login'
  const { pathname, search } = new URL(returnTo)
  return `/login?${new URLSearchParams({ from: pathname + search })}`
}

export async function api<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const { authenticated = true, returnTo, ...init } = options
  const headers = new Headers(init.headers)
  const token = authenticated ? getToken() : null
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (init.body) headers.set('Content-Type', 'application/json')

  const { response, text } = await send(`/api${path}`, { ...init, headers })
  if (response.status === 401 && authenticated) {
    clearToken()
    throw redirect(loginPath(returnTo))
  }
  const body = parse(text)
  if (!response.ok) throw new ApiError(response.status, `Request failed (HTTP ${response.status})`, body as ErrorBody)
  if (response.status === 204) return undefined as T
  if (body === undefined) throw new ApiError(response.status, 'The server sent an unreadable response.')
  return body as T
}

export function loadPage<T>(path: string, request: Request) {
  return api<Page<T>>(path + new URL(request.url).search, { signal: request.signal, returnTo: request.url })
}

async function send(url: string, init: RequestInit) {
  try {
    const response = await fetch(url, init)
    return { response, text: await response.text() }
  } catch (error) {
    if (init.signal?.aborted) throw error
    throw new ApiError(0, 'Cannot reach the server. Check your connection.')
  }
}

function parse(text: string): unknown {
  try {
    return JSON.parse(text)
  } catch {
    return undefined
  }
}
