import type { RouteObject } from 'react-router'
import { lookupLabels, products, warehouses } from '~/modules/catalog'
import { api, loadPage, type Page } from '~/shared/api'
import { dueSoon, expired } from './expiry'
import type { InventoryLot, StockMovement } from './types'

const MOVEMENTS_SHOWN = 50

export const inventoryLotsRoute = {
  path: '/inventory-lots',
  lazy: { Component: async () => (await import('./InventoryLotsPage')).InventoryLotsPage },
  loader: ({ request }) => loadPage<InventoryLot>('/inventory-lots', request),
} satisfies RouteObject

export const lotsPath = (expiryBefore: string) => `${inventoryLotsRoute.path}?expiryBefore=${expiryBefore}`

// A function, because the dates move on while the app stays open
export const lotLinks = () => [
  { to: inventoryLotsRoute.path, label: 'All' },
  { to: lotsPath(expired()), label: 'Expired' },
  { to: lotsPath(dueSoon()), label: 'Due in 30 days' },
]

export const inventoryLotRoute = {
  path: '/inventory-lots/:id',
  lazy: { Component: async () => (await import('./InventoryLotPage')).InventoryLotPage },
  loader: ({ request, params }) => loadLot(params.id!, request),
} satisfies RouteObject

async function loadLot(id: string, request: Request) {
  const options = { signal: request.signal, returnTo: request.url }
  const movementQuery = new URLSearchParams({ lotId: id, size: String(MOVEMENTS_SHOWN) })
  const [lot, movements] = await Promise.all([
    api<InventoryLot>(`/inventory-lots/${encodeURIComponent(id)}`, options),
    api<Page<StockMovement>>(`/stock-movements?${movementQuery}`, options),
  ])
  const names = await Promise.all([
    lookupLabels(products, [lot.productId], request),
    lookupLabels(warehouses, [lot.warehouseId], request),
  ])
  return { lot, movements, names: Object.assign({}, ...names) as Record<string, string> }
}
