import { vi } from 'vitest'

export function stubStorage() {
  const items = new Map<string, string>()
  vi.stubGlobal('localStorage', {
    getItem: (key: string) => items.get(key) ?? null,
    setItem: (key: string, value: string) => items.set(key, value),
    removeItem: (key: string) => items.delete(key),
  })
}

export function stubFetch(status: number, body?: unknown) {
  const text = body === undefined || typeof body === 'string' ? body : JSON.stringify(body)
  const fetch = vi.fn(async (_url: string, _init: RequestInit) => new Response(text, { status }))
  vi.stubGlobal('fetch', fetch)
  return fetch
}

export function makeToken(claims: object = {}) {
  const payload = { sub: 'an.nguyen', role: 'STAFF', uid: 'u1', exp: Date.now() / 1000 + 60, ...claims }
  const encoded = btoa(JSON.stringify(payload)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=/g, '')
  return `header.${encoded}.signature`
}
