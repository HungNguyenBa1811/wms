import type { RouteObject } from 'react-router'
import { loadPage } from '~/shared/api'
import type { InventoryLot } from './types'

export const inventoryLotsRoute = {
  path: '/inventory-lots',
  lazy: { Component: async () => (await import('./InventoryLotsPage')).InventoryLotsPage },
  loader: ({ request }) => loadPage<InventoryLot>('/inventory-lots', request),
} satisfies RouteObject
