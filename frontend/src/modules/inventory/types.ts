export interface InventoryLot {
  id: string
  warehouseId: string
  productId: string
  lotNumber: string
  expiryDate: string | null
  quantity: number
  updatedAt: string
}
