import type { RouteObject } from 'react-router'
import { loadDashboard } from './requests'

export const dashboardRoute = {
  path: '/dashboard',
  lazy: { Component: async () => (await import('./DashboardPage')).DashboardPage },
  loader: ({ request }) => loadDashboard(request),
} satisfies RouteObject
