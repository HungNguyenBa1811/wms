import type { RouteObject } from 'react-router'
import { loadPage } from '~/shared/api'
import type { PurchaseOrder } from './types'

export const purchaseOrdersRoute = {
  path: '/purchase-orders',
  lazy: { Component: async () => (await import('./PurchaseOrdersPage')).PurchaseOrdersPage },
  loader: ({ request }) => loadPage<PurchaseOrder>('/purchase-orders', request),
} satisfies RouteObject
