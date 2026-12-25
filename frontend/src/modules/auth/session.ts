import { api, clearToken, setToken } from '~/shared/api'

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
