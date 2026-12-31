import { Form, useActionData, useNavigation } from 'react-router'
import { can } from '~/modules/auth'
import type { SaveResult } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button } from '~/shared/ui'
import type { PurchaseOrder } from './types'

interface Props {
  order: PurchaseOrder
  names: Record<string, string>
}

export function ReceiptNotice({ order, names }: Props) {
  const { t } = useTranslation()
  const { saved, failure } = useActionData<SaveResult<string>>() ?? {}
  const waiting = order.status === 'RECEIVING' && !order.receiptOverdue

  if (waiting) {
    return (
      <div role="status" className="my-6 rounded-lg border bg-muted p-4 text-sm">
        <p className="m-0 font-medium">
          <i className="fas fa-spinner fa-pulse mr-2" aria-hidden />
          {t('orders.awaiting')}
        </p>
        <p className="mt-2 mb-0 text-muted-foreground">{t('orders.awaitingNote')}</p>
      </div>
    )
  }
  if (saved) {
    return (
      <p role="status" className="my-6">
        <i className="fas fa-check-circle mr-2" aria-hidden />
        {saved}
      </p>
    )
  }
  if (!order.receiptOverdue && !order.lastError) return null

  return (
    <div role="status" className="my-6 rounded-lg border bg-muted p-4 text-sm wrap-anywhere">
      <p className="m-0 font-medium">
        <i className="fas fa-exclamation-triangle mr-2" aria-hidden />
        {t(`orders.notice.${order.status}`)}
      </p>
      {order.lastError && <p className="mt-2 mb-0">{withNames(order.lastError, names)}</p>}
      {order.receiptOverdue && can('receive') && (
        <>
          {failure && <p role="alert" className="mt-2 mb-0 text-destructive">{failure.message}</p>}
          <SettleReceipt canReconcile={can('manage')} />
        </>
      )}
    </div>
  )
}

/** Inventory only knows the ID of a product */
const withNames = (message: string, names: Record<string, string>) =>
  Object.entries(names).reduce((text, [id, name]) => text.replaceAll(id, name), message)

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
