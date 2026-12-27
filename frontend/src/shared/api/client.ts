import { redirect } from 'react-router'
import { getLanguage, t } from '~/shared/i18n'
import { readSettings } from '~/shared/settings'
import { clearToken, getToken } from '~/shared/token'
import { ApiError, type ErrorBody } from './errors'
import type { Page } from './types'

type ApiOptions = RequestInit & { authenticated?: boolean; returnTo?: string }

export function loginPath(returnTo?: string) {
  if (!returnTo) return '/login'
  const { pathname, search } = new URL(returnTo)
  return `/login?${new URLSearchParams({ from: pathname + search })}`
}

export async function api<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const { status, text } = await request(path, options)
  if (status === 204) return undefined as T
  const body = parse(text)
  if (body === undefined) throw new ApiError(status, t('api.unreadable'))
  return body as T
}

export async function apiText(path: string, options: ApiOptions = {}) {
  return (await request(path, options)).text
}

export async function loadPage<T>(path: string, request: Request) {
  const url = new URL(request.url)
  const query = new URLSearchParams(url.search)
  if (!query.has('size')) query.set('size', String(readSettings().pageSize))
  const page = await api<Page<T>>(`${path}?${query}`, { signal: request.signal, returnTo: request.url })
  const lastPage = Math.max(page.totalPages - 1, 0)
  if (page.page > lastPage) {
    url.searchParams.set('page', String(lastPage))
    throw redirect(url.pathname + url.search)
  }
  return page
}

async function request(path: string, { authenticated = true, returnTo, ...init }: ApiOptions) {
  const headers = new Headers(init.headers)
  const token = authenticated ? getToken() : null
  if (token) headers.set('Authorization', `Bearer ${token}`)
  headers.set('Accept-Language', getLanguage())
  if (init.body) headers.set('Content-Type', 'application/json')

  const { response, text } = await send(`/api${path}`, { ...init, headers })
  if (response.status === 401 && authenticated) {
    clearToken()
    throw redirect(loginPath(returnTo))
  }
  if (!response.ok) {
    throw new ApiError(response.status, t('api.failed', { status: response.status }), parse(text) as ErrorBody)
  }
  return { status: response.status, text }
}

async function send(url: string, init: RequestInit) {
  try {
    const response = await fetch(url, init)
    return { response, text: await response.text() }
  } catch (error) {
    if (init.signal?.aborted) throw error
    throw new ApiError(0, t('api.offline'))
  }
}

function parse(text: string): unknown {
  try {
    return JSON.parse(text)
  } catch {
    return undefined
  }
}
