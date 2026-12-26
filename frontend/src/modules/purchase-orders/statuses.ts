import type { PurchaseOrderStatus } from './types'

export const statuses = {
  PENDING: { label: 'Pending', icon: 'far fa-clock', style: 'bg-primary text-primary-foreground' },
  RECEIVING: { label: 'Receiving', icon: 'fas fa-adjust', style: 'border-input' },
  RECEIVED: { label: 'Received', icon: 'fas fa-check', style: 'text-muted-foreground' },
} satisfies Record<PurchaseOrderStatus, { label: string; icon: string; style: string }>
