import { can } from '~/modules/auth'
import { useLoaderData, useLocation, useSearchParams } from 'react-router'
import { RecordFilters, supplierFilter, warehouseFilter, type Filter } from '~/modules/catalog'
import { formatDateTime } from '~/shared/format'
import { t, useTranslation } from '~/shared/i18n'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import { LinkButton } from '~/shared/ui'
import { OrderStatus } from './OrderStatus'
import { newOrderRoute, type purchaseOrdersRoute } from './routes'
import { statusNames } from './statuses'
import type { PurchaseOrderStatus } from './types'

const filters = (): Filter[] => [
  {
    type: 'choice',
    name: 'status',
    label: 'fields.status',
    empty: 'orders.allStatuses',
    choices: statusNames.map((value) => ({ value, label: t(`orders.status.${value}`) })),
  },
  supplierFilter,
  warehouseFilter,
  { type: 'period', name: 'period', label: 'fields.created', empty: 'orders.createdAnyTime' },
  {
    type: 'choice',
    name: 'sort',
    label: 'orders.order',
    empty: 'orders.newestFirst',
    choices: [{ value: 'createdAt,asc', label: t('orders.oldestFirst') }],
  },
]
const columns = () => [
  { label: t('fields.status') },
  { label: t('fields.warehouseId') },
  { label: t('fields.lineItems'), numeric: true },
  { label: t('fields.created') },
  { label: t('fields.createdBy') },
  { label: t('fields.receivedBy') },
]

export function PurchaseOrdersPage() {
  const { t } = useTranslation()
  const { data, names } = useLoaderData<typeof purchaseOrdersRoute.loader>()
  const { pathname, search } = useLocation()
  const status = useSearchParams()[0].get('status') as PurchaseOrderStatus | null
  const title = status ? t(`orders.titles.${status}`) : t('orders.title')

  return (
    <ListPage
      data={data}
      header={
        <>
          <ListHeading title={title} count={t('orders.count', { count: data.totalElements })}>
            {can('purchase') && (
              <LinkButton className="h-10 px-4" to={newOrderRoute.path + search}>
                <i className="fas fa-plus" aria-hidden />
                {t('orders.new')}
              </LinkButton>
            )}
          </ListHeading>
          <RecordFilters filters={filters()} names={names} />
        </>
      }
    >
      <ItemTable
        label={title}
        name={t('fields.supplierAndOrder')}
        columns={columns()}
        items={data.content.map((order) => ({
          id: order.id,
          title: names[order.supplierId],
          note: order.id,
          to: `${pathname}/${order.id}${search}`,
          cells: [
            <OrderStatus key="status" status={order.status} />,
            names[order.warehouseId],
            order.items.length,
            formatDateTime(order.createdAt),
            order.createdBy ?? '—',
            order.receivedBy?.username ?? '—',
          ],
        }))}
        empty={t('orders.empty')}
      />
    </ListPage>
  )
}
