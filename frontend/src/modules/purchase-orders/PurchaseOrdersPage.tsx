import { useLoaderData, useLocation, useSearchParams } from 'react-router'
import { RecordFilters, supplierFilter, warehouseFilter, type Filter } from '~/modules/catalog'
import { formatDateTime } from '~/shared/format'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import { OrderStatus } from './OrderStatus'
import type { purchaseOrdersRoute } from './routes'
import { statuses } from './statuses'
import type { PurchaseOrderStatus } from './types'

const filters: Filter[] = [
  {
    type: 'choice',
    name: 'status',
    label: 'Status',
    empty: 'All statuses',
    choices: Object.entries(statuses).map(([value, { label }]) => ({ value, label })),
  },
  supplierFilter,
  warehouseFilter,
  { type: 'period', name: 'period', label: 'Created', empty: 'Created any time' },
]
const columns = [
  { label: 'Status' },
  { label: 'Warehouse' },
  { label: 'Line items', numeric: true },
  { label: 'Created' },
  { label: 'Created by' },
  { label: 'Received by' },
]

export function PurchaseOrdersPage() {
  const { data, names } = useLoaderData<typeof purchaseOrdersRoute.loader>()
  const { pathname, search } = useLocation()
  const status = useSearchParams()[0].get('status') as PurchaseOrderStatus | null
  const title = status ? `${statuses[status].label} orders` : 'Purchase orders'

  return (
    <ListPage
      data={data}
      header={
        <>
          <ListHeading title={title} count={data.totalElements} unit="order" />
          <RecordFilters filters={filters} names={names} />
        </>
      }
    >
      <ItemTable
        label={title}
        name="Supplier and order"
        columns={columns}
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
        empty="No purchase orders found"
      />
    </ListPage>
  )
}
