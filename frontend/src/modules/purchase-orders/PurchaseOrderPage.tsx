import { useLoaderData, useLocation } from 'react-router'
import { can } from '~/modules/auth'
import { products, RecordLink, suppliers, warehouses } from '~/modules/catalog'
import { formatDateTime, formatMoney, formatNumber } from '~/shared/format'
import { t, useTranslation } from '~/shared/i18n'
import { Detail, DetailList } from '~/shared/lists'
import { BackLink } from '~/shared/navigation'
import { LinkButton, Table, TableBody, TableCell, TableFooter, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { OrderStatus } from './OrderStatus'
import { ReceiptNotice } from './ReceiptNotice'
import { orderPath } from './requests'
import { purchaseOrdersRoute, type purchaseOrderRoute } from './routes'
import { useReceiptUpdates } from './useReceiptUpdates'

const event = (at: string, by?: string | null) =>
  by ? t('common.atBy', { time: formatDateTime(at), user: by }) : formatDateTime(at)

export function PurchaseOrderPage() {
  const { t } = useTranslation()
  const { order, names } = useLoaderData<typeof purchaseOrderRoute.loader>()
  const { search } = useLocation()
  useReceiptUpdates(order)
  const pending = order.status === 'PENDING'
  const total = order.items.reduce((sum, item) => sum + item.quantity * item.unitCost, 0)

  return (
    <div className="max-w-4xl">
      <BackLink list={purchaseOrdersRoute.path} listName={t('places.orders')} />
      <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
        <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{t('orders.one')}</h1>
        <OrderStatus status={order.status} />
        {pending && can('receive') && (
          <LinkButton className="ml-auto h-10 px-4" to={orderPath(order.id, 'receive') + search}>
            {t('orders.receive')}
          </LinkButton>
        )}
      </div>
      <ReceiptNotice order={order} names={names} />
      <DetailList>
        <Detail label={t('orders.id')}>{order.id}</Detail>
        <Detail label={t('fields.supplierId')}>
          <RecordLink resource={suppliers} id={order.supplierId} names={names} />
        </Detail>
        <Detail label={t('fields.warehouseId')}>
          <RecordLink resource={warehouses} id={order.warehouseId} names={names} />
        </Detail>
        <Detail label={t('fields.created')}>{event(order.createdAt, order.createdBy)}</Detail>
        <Detail label={t('fields.received')}>
          {order.receivedAt ? event(order.receivedAt, order.receivedBy?.username) : '—'}
        </Detail>
      </DetailList>
      <div className="mt-8 mb-4 flex flex-wrap items-center gap-3">
        <h2 className="m-0 text-lg font-semibold">{t('fields.lineItems')}</h2>
        {pending && can('purchase') && (
          <LinkButton variant="outline" className="ml-auto h-10 px-4" to={orderPath(order.id, 'add-product') + search}>
            <i className="fas fa-plus" aria-hidden />
            {t('orders.addProduct')}
          </LinkButton>
        )}
      </div>
      <Table aria-label={t('fields.lineItems')}>
        <TableHeader>
          <TableRow>
            <TableHead>{t('fields.productId')}</TableHead>
            <TableHead className="text-right">{t('fields.quantity')}</TableHead>
            <TableHead className="text-right">{t('fields.unitCost')}</TableHead>
            <TableHead className="text-right">{t('orders.lineTotal')}</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {order.items.map((item) => (
            <TableRow key={item.id}>
              <TableCell className="min-w-32 wrap-anywhere whitespace-normal">
                <RecordLink resource={products} id={item.productId} names={names} />
              </TableCell>
              <TableCell className="text-right">{formatNumber(item.quantity)}</TableCell>
              <TableCell className="text-right">{formatMoney(item.unitCost)}</TableCell>
              <TableCell className="text-right">{formatMoney(item.quantity * item.unitCost)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
        <TableFooter>
          <TableRow>
            <TableCell colSpan={3}>{t('common.total')}</TableCell>
            <TableCell className="text-right">{formatMoney(total)}</TableCell>
          </TableRow>
        </TableFooter>
      </Table>
    </div>
  )
}
