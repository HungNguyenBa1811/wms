export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalPages: number
  totalElements: number
}

export type PurchaseOrderStatus = 'PENDING' | 'RECEIVING' | 'RECEIVED'

export interface PurchaseOrder {
  id: string
  supplierId: string
  warehouseId: string
  status: PurchaseOrderStatus
  createdAt: string
  createdBy: string | null
  receivedAt: string | null
  receivedBy: { id: string; username: string } | null
  items: { id: string; productId: string; quantity: number; unitCost: number }[]
}

export interface InventoryLot {
  id: string
  warehouseId: string
  productId: string
  lotNumber: string
  expiryDate: string | null
  quantity: number
  updatedAt: string
}
