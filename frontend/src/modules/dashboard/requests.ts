import { lookupLabels, products, suppliers } from '~/modules/catalog'
import { dueSoon, expired, type InventoryLot, type StockMovement } from '~/modules/inventory'
import type { PurchaseOrder } from '~/modules/purchase-orders'
import { loadRecentInbound, loadStockExpiry } from '~/modules/reports'
import { api, ApiError, type Page } from '~/shared/api'
import type { DashboardData, Panel } from './types'

const ROWS = 5

export async function loadDashboard(request: Request): Promise<DashboardData> {
  const panel = <T>(path: string, query: Record<string, string>) =>
    settle(
      api<Page<T>>(`${path}?${new URLSearchParams({ size: String(ROWS), ...query })}`, {
        signal: request.signal,
        returnTo: request.url,
      }).then((page) => ({ rows: page.content, total: page.totalElements })),
    )
  const chart = <T>(load: Promise<T[]>) => settle(load.then((rows) => ({ rows, total: rows.length })))

  const [pending, receiving, expiredLots, dueSoonLots, movements, inbound, stockExpiry] = await Promise.all([
    panel<PurchaseOrder>('/purchase-orders', { status: 'PENDING', sort: 'createdAt,asc' }),
    panel<PurchaseOrder>('/purchase-orders', { status: 'RECEIVING', sort: 'createdAt,asc' }),
    panel<InventoryLot>('/inventory-lots', { expiryBefore: expired(), size: '1' }),
    panel<InventoryLot>('/inventory-lots', { expiryBefore: dueSoon() }),
    panel<StockMovement>('/stock-movements', {}),
    chart(loadRecentInbound(request)),
    chart(loadStockExpiry(request)),
  ])
  const [productNames, supplierNames] = await Promise.all([
    lookupLabels(products, [...dueSoonLots.rows, ...movements.rows].map((row) => row.productId), request),
    lookupLabels(suppliers, [...pending.rows, ...receiving.rows].map((order) => order.supplierId), request),
  ])
  const names = { ...productNames, ...supplierNames }
  return { pending, receiving, expired: expiredLots, dueSoon: dueSoonLots, movements, inbound, stockExpiry, names }
}

// One service being down should not hide the figures of the others
async function settle<T>(load: Promise<Panel<T>>): Promise<Panel<T>> {
  try {
    return await load
  } catch (error) {
    if (!(error instanceof ApiError)) throw error
    return { rows: [], total: null, error: error.message }
  }
}
