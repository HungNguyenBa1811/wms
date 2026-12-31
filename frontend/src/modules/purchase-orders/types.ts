export type PurchaseOrderStatus = 'PENDING' | 'RECEIVING' | 'RECEIVED'

export interface PurchaseOrder {
  id: string
  supplierId: string
  warehouseId: string
  status: PurchaseOrderStatus
  createdAt: string
  createdBy: string | null
  receiptOverdue: boolean
  lastError: string | null
  receivedAt: string | null
  receivedBy: { id: string; username: string } | null
  items: { id: string; productId: string; quantity: number; unitCost: number }[]
}
