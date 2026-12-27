import type { RouteObject } from 'react-router'
import { loadNames, lookupLabels, productFilter, products, warehouseFilter, warehouses } from '~/modules/catalog'
import { api, loadPage, type Page } from '~/shared/api'
import { t } from '~/shared/i18n'
import { dueSoon, expired } from './expiry'
import type { InventoryLot, StockMovement } from './types'

const MOVEMENTS_SHOWN = 50

export const inventoryLotsRoute = {
  path: '/inventory-lots',
  lazy: { Component: async () => (await import('./InventoryLotsPage')).InventoryLotsPage },
  loader: ({ request }) => loadLots(request),
} satisfies RouteObject

export const lotsPath = (expiryBefore: string) => `${inventoryLotsRoute.path}?expiryBefore=${expiryBefore}`

// A function, because the dates move on while the app stays open
export const lotLinks = () => [
  { to: inventoryLotsRoute.path, label: t('nav.all') },
  { to: lotsPath(expired()), label: t('nav.expired') },
  { to: lotsPath(dueSoon()), label: t('nav.dueSoon') },
]

export const inventoryLotRoute = {
  path: '/inventory-lots/:id',
  lazy: { Component: async () => (await import('./InventoryLotPage')).InventoryLotPage },
  loader: ({ request, params }) => loadLot(params.id!, request),
} satisfies RouteObject

async function loadLots(request: Request) {
  const data = await loadPage<InventoryLot>('/inventory-lots', request)
  const chosen = Object.fromEntries(new URL(request.url).searchParams)
  return { data, names: await loadNames([productFilter, warehouseFilter], [...data.content, chosen], request) }
}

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
