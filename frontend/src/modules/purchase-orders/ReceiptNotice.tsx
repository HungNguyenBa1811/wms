import { formatDateTime } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import type { PurchaseOrder } from './types'

export function ReceiptNotice({ order }: { order: PurchaseOrder }) {
  const { t } = useTranslation()
  const receiving = order.status === 'RECEIVING'
  if (!receiving && !order.lastError) return null

  return (
    <div role="status" className="my-6 rounded-lg border bg-muted p-4 text-sm wrap-anywhere">
      <p className="m-0 font-medium">
        <i className="fas fa-exclamation-triangle mr-2" aria-hidden />
        {receiving ? t('orders.notConfirmed') : t('orders.notCompleted')}
      </p>
      {order.lastError && <p className="mt-2 mb-0">{order.lastError}</p>}
      {receiving && (
        <p className="mt-2 mb-0 text-muted-foreground">
          {order.nextRetryAt
            ? t('orders.retryDue', { number: order.retryCount + 1, time: formatDateTime(order.nextRetryAt) })
            : t('orders.retriesStopped', { number: order.retryCount })}
        </p>
      )}
    </div>
  )
}
