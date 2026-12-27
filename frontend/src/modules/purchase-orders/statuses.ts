import type { PurchaseOrderStatus } from './types'

export const statuses = {
  PENDING: { icon: 'far fa-clock', style: 'bg-primary text-primary-foreground' },
  RECEIVING: { icon: 'fas fa-adjust', style: 'border-input' },
  RECEIVED: { icon: 'fas fa-check', style: 'text-muted-foreground' },
} satisfies Record<PurchaseOrderStatus, { icon: string; style: string }>

export const statusNames = Object.keys(statuses) as PurchaseOrderStatus[]
