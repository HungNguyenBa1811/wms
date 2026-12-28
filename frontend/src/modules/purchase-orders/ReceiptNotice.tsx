import { Form, useActionData, useNavigation } from 'react-router'
import { isAdmin } from '~/modules/auth'
import { formatDateTime } from '~/shared/format'
import type { SaveResult } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button } from '~/shared/ui'
import type { PurchaseOrder } from './types'

export function ReceiptNotice({ order }: { order: PurchaseOrder }) {
  const { t } = useTranslation()
  const { saved, failure } = useActionData<SaveResult<string>>() ?? {}
  const receiving = order.status === 'RECEIVING'

  if (saved) {
    return (
      <p role="status" className="my-6">
        <i className="fas fa-check-circle mr-2" aria-hidden />
        {saved}
      </p>
    )
  }
  if (!receiving && !order.lastError) return null

  return (
    <div role="status" className="my-6 rounded-lg border bg-muted p-4 text-sm wrap-anywhere">
      <p className="m-0 font-medium">
        <i className="fas fa-exclamation-triangle mr-2" aria-hidden />
        {receiving ? t('orders.notConfirmed') : t('orders.notCompleted')}
      </p>
      {order.lastError && <p className="mt-2 mb-0">{order.lastError}</p>}
      {receiving && (
        <>
          <p className="mt-2 mb-0 text-muted-foreground">
            {order.nextRetryAt
              ? t('orders.retryDue', { number: order.retryCount + 1, time: formatDateTime(order.nextRetryAt) })
              : t('orders.retriesStopped', { number: order.retryCount })}
          </p>
          {failure && failure.message !== order.lastError && (
            <p role="alert" className="mt-2 mb-0 text-destructive">{failure.message}</p>
          )}
          <SettleReceipt canReconcile={order.nextRetryAt === null && isAdmin()} />
        </>
      )}
    </div>
  )
}

function SettleReceipt({ canReconcile }: { canReconcile: boolean }) {
  const { t } = useTranslation()
  const submitting = useNavigation().state !== 'idle'
  return (
    <Form method="post" className="mt-4 grid gap-3">
      <p className="m-0 text-muted-foreground">{t(canReconcile ? 'orders.reconcileNote' : 'orders.retryNote')}</p>
      <div className="flex flex-wrap gap-3">
        {canReconcile && (
          <Button type="submit" name="intent" value="reconcile" className="h-10 px-4" disabled={submitting}>
            {t('orders.reconcile')}
          </Button>
        )}
        <Button type="submit" name="intent" value="retry" variant="outline" className="h-10 px-4" disabled={submitting}>
          <i className="fas fa-redo" aria-hidden />
          {t('orders.sendAgain')}
        </Button>
      </div>
    </Form>
  )
}
