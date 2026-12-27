import type { RouteObject } from 'react-router'
import { loadNames, lookupLabels, products, supplierFilter, suppliers, warehouseFilter, warehouses } from '~/modules/catalog'
import { api, loadPage } from '~/shared/api'
import { t } from '~/shared/i18n'
import { statusNames } from './statuses'
import type { PurchaseOrder, PurchaseOrderStatus } from './types'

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

export const purchaseOrderRoute = {
  path: '/purchase-orders/:id',
  lazy: { Component: async () => (await import('./PurchaseOrderPage')).PurchaseOrderPage },
  loader: ({ request, params }) => loadOrder(params.id!, request),
} satisfies RouteObject

async function loadOrders(request: Request) {
  const data = await loadPage<PurchaseOrder>('/purchase-orders', request)
  const chosen = Object.fromEntries(new URL(request.url).searchParams)
  return { data, names: await loadNames([supplierFilter, warehouseFilter], [...data.content, chosen], request) }
}

async function loadOrder(id: string, request: Request) {
  const order = await api<PurchaseOrder>(`/purchase-orders/${encodeURIComponent(id)}`, {
    signal: request.signal,
    returnTo: request.url,
  })
  const names = await Promise.all([
    lookupLabels(suppliers, [order.supplierId], request),
    lookupLabels(warehouses, [order.warehouseId], request),
    lookupLabels(products, order.items.map((item) => item.productId), request),
  ])
  return { order, names: Object.assign({}, ...names) as Record<string, string> }
}
