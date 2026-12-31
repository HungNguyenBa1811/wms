import type { RouteObject } from 'react-router'
import { requirePermission } from '~/modules/auth'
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
  loader: (args) => requirePermission(args, 'purchase'),
  action(args) {
    requirePermission(args, 'purchase')
    return createOrder(args.request)
  },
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
  loader(args) {
    requirePermission(args, 'purchase')
    return loadPendingOrder(args.params.id!, args.request)
  },
  action(args) {
    requirePermission(args, 'purchase')
    return addItem(args.params.id!, args.request)
  },
} satisfies RouteObject

export const receiveOrderRoute = {
  path: '/purchase-orders/:id/receive',
  lazy: { Component: async () => (await import('./ReceiveOrderPage')).ReceiveOrderPage },
  loader(args) {
    requirePermission(args, 'receive')
    return loadPendingOrder(args.params.id!, args.request)
  },
  action(args) {
    requirePermission(args, 'receive')
    return receiveOrder(args.params.id!, args.request)
  },
} satisfies RouteObject

export const orderRoutes = [purchaseOrdersRoute, newOrderRoute, purchaseOrderRoute, addItemRoute, receiveOrderRoute]
