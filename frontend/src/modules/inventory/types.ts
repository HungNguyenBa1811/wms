export interface InventoryLot {
  id: string
  warehouseId: string
  productId: string
  lotNumber: string
  expiryDate: string | null
  quantity: number
  createdAt: string
  createdBy: string | null
  updatedAt: string
}

export interface StockMovement {
  id: string
  warehouseId: string
  productId: string
  lotId: string
  lotNumber: string
  expiryDate: string | null
  movementType: 'IN' | 'OUT'
  quantity: number
  reason: string
  createdAt: string
  createdBy: string | null
}
