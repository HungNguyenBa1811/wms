import type { RouteObject } from 'react-router'
import { t } from '~/shared/i18n'
import { addItem, createOrder, loadOrder, loadOrders, loadPendingOrder, receiveOrder, settleReceipt } from './requests'
import { statusNames } from './statuses'
import type { PurchaseOrderStatus } from './types'

export const purchaseOrdersRoute = {
  path: '/purchase-orders',
  lazy: { Component: async () => (await import('./PurchaseOrdersPage')).PurchaseOrdersPage },
  loader: ({ request }) => loadOrders(request),
} satisfies RouteObject

export const ordersPath = (status: PurchaseOrderStatus) => `${purchaseOrdersRoute.path}?status=${status}`

export const orderLinks = () => [
  { to: purchaseOrdersRoute.path, label: t('nav.all') },
  ...statusNames.map((status) => ({ to: ordersPath(status), label: t(`orders.status.${status}`) })),
]

export const newOrderRoute = {
  path: '/purchase-orders/new',
  lazy: { Component: async () => (await import('./NewOrderPage')).NewOrderPage },
  action: ({ request }) => createOrder(request),
} satisfies RouteObject

export const purchaseOrderRoute = {
  path: '/purchase-orders/:id',
  lazy: { Component: async () => (await import('./PurchaseOrderPage')).PurchaseOrderPage },
  loader: ({ request, params }) => loadOrder(params.id!, request),
  action: ({ request, params }) => settleReceipt(params.id!, request),
} satisfies RouteObject

export const addItemRoute = {
  path: '/purchase-orders/:id/add-product',
  lazy: { Component: async () => (await import('./AddItemPage')).AddItemPage },
  loader: ({ request, params }) => loadPendingOrder(params.id!, request),
  action: ({ request, params }) => addItem(params.id!, request),
} satisfies RouteObject

export const receiveOrderRoute = {
  path: '/purchase-orders/:id/receive',
  lazy: { Component: async () => (await import('./ReceiveOrderPage')).ReceiveOrderPage },
  loader: ({ request, params }) => loadPendingOrder(params.id!, request),
  action: ({ request, params }) => receiveOrder(params.id!, request),
} satisfies RouteObject

export const orderRoutes = [purchaseOrdersRoute, newOrderRoute, purchaseOrderRoute, addItemRoute, receiveOrderRoute]
