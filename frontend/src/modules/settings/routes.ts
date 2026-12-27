import type { RouteObject } from 'react-router'

export const settingsRoute = {
  path: '/settings',
  lazy: { Component: async () => (await import('./SettingsPage')).SettingsPage },
} satisfies RouteObject
