import { redirect, type RouteObject } from 'react-router'
import { getToken } from '~/shared/api'
import { signIn } from './session'

export const loginRoute = {
  path: '/login',
  lazy: { Component: async () => (await import('./LoginPage')).LoginPage },
  async action({ request }) {
    const form = await request.formData()
    try {
      await signIn(form)
    } catch (error) {
      return error instanceof Error ? error.message : 'Unable to sign in'
    }
    return redirect('/')
  },
} satisfies RouteObject

export function requireAuth() {
  return getToken() ? null : redirect(loginRoute.path)
}
