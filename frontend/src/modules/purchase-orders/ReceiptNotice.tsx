import { formatDateTime } from '~/shared/format'
import type { PurchaseOrder } from './types'

export function ReceiptNotice({ order }: { order: PurchaseOrder }) {
  const receiving = order.status === 'RECEIVING'
  if (!receiving && !order.lastError) return null

  return (
    <div role="status" className="my-6 rounded-lg border bg-muted p-4 text-sm wrap-anywhere">
      <p className="m-0 font-medium">
        <i className="fas fa-exclamation-triangle mr-2" aria-hidden />
        {receiving ? 'Inventory has not confirmed this receipt' : 'The last receipt was not completed'}
      </p>
      {order.lastError && <p className="mt-2 mb-0">{order.lastError}</p>}
      {receiving && (
        <p className="mt-2 mb-0 text-muted-foreground">
          {order.nextRetryAt
            ? `Automatic retry number ${order.retryCount + 1} is due at ${formatDateTime(order.nextRetryAt)}.`
            : `Automatic retries stopped after attempt ${order.retryCount}, so an admin needs to reconcile this receipt.`}
        </p>
      )}
    </div>
  )
}
