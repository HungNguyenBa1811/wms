export interface DailyInbound {
  reportDate: string
  warehouseId: string
  productId: string
  totalQuantity: number
  movementCount: number
}

export interface InboundSummary {
  key: string
  totalQuantity: number
  movementCount: number
}

export interface StockSummary {
  warehouseId: string
  totalQuantity: number
  productCount: number
  lotCount: number
}

export type ExpiryBucket = 'EXPIRED' | 'WITHIN_30_DAYS' | 'WITHIN_60_DAYS' | 'WITHIN_90_DAYS' | 'LATER' | 'NO_EXPIRY'

export interface ExpirySummary {
  bucket: ExpiryBucket
  totalQuantity: number
  lotCount: number
}

export interface SupplierPerformance {
  supplierId: string
  supplierName: string
  orderCount: number
  receivedCount: number
  orderValue: number
  averageLeadTimeHours: number | null
}

/** Stock of one product in one warehouse, over all its lots */
export interface Balance {
  id: string
  warehouseId: string
  productId: string
  quantity: number
  updatedAt: string
}
