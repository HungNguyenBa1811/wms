import type { RouteObject } from 'react-router'
import { vi } from 'vitest'

export function stubStorage() {
  const items = new Map<string, string>()
  vi.stubGlobal('localStorage', {
    getItem: (key: string) => items.get(key) ?? null,
    setItem: (key: string, value: string) => items.set(key, value),
    removeItem: (key: string) => items.delete(key),
  })
}

/** The <html> element, which holds the theme, the row height and the language */
export function stubRoot() {
  const root = { classList: { toggle: vi.fn() }, dataset: {} as Record<string, string>, lang: '' }
  vi.stubGlobal('document', { documentElement: root })
  return root
}

export function stubFetch(status: number, body?: unknown) {
  const text = body === undefined || typeof body === 'string' ? body : JSON.stringify(body)
  const fetch = vi.fn(async (_url: string, _init: RequestInit) => new Response(text, { status }))
  vi.stubGlobal('fetch', fetch)
  return fetch
}

export function makeToken(claims: object = {}) {
  const payload = { sub: 'an.nguyen', role: 'WAREHOUSE_STAFF', uid: 'u1', exp: Date.now() / 1000 + 60, ...claims }
  const encoded = btoa(JSON.stringify(payload)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=/g, '')
  return `header.${encoded}.signature`
}

export type Reply = [status: number, body?: unknown]

export const pageOf = (content: unknown[], page = 0, totalPages = 1) => ({
  content,
  page,
  size: 20,
  totalPages,
  totalElements: content.length,
})

export function stubApi(replies: Record<string, Reply>) {
  const calls: { key: string; query: URLSearchParams; headers: Headers; body?: unknown }[] = []
  vi.stubGlobal('fetch', async (path: string, init: RequestInit) => {
    const url = new URL(path, 'http://app')
    const key = `${init.method ?? 'GET'} ${url.pathname.replace('/api', '')}`
    calls.push({ key, query: url.searchParams, headers: new Headers(init.headers), body: init.body ? JSON.parse(init.body as string) : undefined })
    const [status, body] = replies[key] ?? [404, { message: `No stub for ${key}` }]
    return new Response(body === undefined ? undefined : JSON.stringify(body), { status })
  })
  return calls
}

// React Router edits `lazy` in place once it resolves, so routers cannot share it
export function fresh(route: RouteObject): RouteObject {
  return { ...route, lazy: route.lazy && { ...route.lazy }, children: route.children?.map(fresh) } as RouteObject
}
