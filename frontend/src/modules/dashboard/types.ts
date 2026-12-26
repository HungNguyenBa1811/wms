import type { Names } from '~/modules/catalog'
import type { InventoryLot, StockMovement } from '~/modules/inventory'
import type { PurchaseOrder } from '~/modules/purchase-orders'
import type { ExpirySummary, InboundSummary } from '~/modules/reports'

export interface Panel<T> {
  rows: T[]
  /** Null when the service did not answer */
  total: number | null
  error?: string
}

export interface DashboardData {
  pending: Panel<PurchaseOrder>
  receiving: Panel<PurchaseOrder>
  expired: Panel<InventoryLot>
  dueSoon: Panel<InventoryLot>
  movements: Panel<StockMovement>
  inbound: Panel<InboundSummary>
  stockExpiry: Panel<ExpirySummary>
  names: Names
}
