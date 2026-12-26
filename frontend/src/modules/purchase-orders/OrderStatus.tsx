import { Badge } from '~/shared/ui'
import { statuses } from './statuses'
import type { PurchaseOrderStatus } from './types'

export function OrderStatus({ status }: { status: PurchaseOrderStatus }) {
  const { label, icon, style } = statuses[status]
  return (
    <Badge
      variant="ghost"
      title={status === 'RECEIVING' ? 'Awaiting inventory confirmation' : undefined}
      className={`h-7 gap-1.5 rounded-md px-2.5 text-[0.8125rem] max-sm:px-1.5 max-sm:text-xs ${style}`}
    >
      <i className={icon} aria-hidden />
      {label}
    </Badge>
  )
}
