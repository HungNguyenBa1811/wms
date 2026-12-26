import { useLoaderData } from 'react-router'
import { dueSoon, expired, formatExpiry, inventoryLotsRoute, lotsPath, Quantity } from '~/modules/inventory'
import { ordersPath, purchaseOrdersRoute } from '~/modules/purchase-orders'
import { ExpiryChart, expiryRoute, InboundChart, inboundRoute, movementsRoute } from '~/modules/reports'
import { formatDateTime } from '~/shared/format'
import { TextLink } from '~/shared/navigation'
import { TableCell, TableRow } from '~/shared/ui'
import { AttentionList } from './AttentionList'
import { DashboardCard } from './DashboardCard'
import { PanelCard } from './PanelCard'
import type { dashboardRoute } from './routes'

const wrap = 'min-w-28 py-2 wrap-anywhere whitespace-normal'
const orderPath = (id: string) => `${purchaseOrdersRoute.path}/${id}`
const lotPath = (id: string) => `${inventoryLotsRoute.path}/${id}`

export function DashboardPage() {
  const data = useLoaderData<typeof dashboardRoute.loader>()
  const { names } = data
  const pendingPath = ordersPath('PENDING')
  const receivingPath = ordersPath('RECEIVING')
  const expiredPath = lotsPath(expired())
  const dueSoonPath = lotsPath(dueSoon())

  return (
    <div className="@container">
      <h1 className="m-0 mb-6 text-2xl font-bold tracking-tight md:mb-8 md:text-[2rem] md:leading-10">Dashboard</h1>
      <div className="grid gap-4 @4xl:grid-cols-[minmax(0,1fr)_20rem]">
        <DashboardCard title="Received in the last 30 days" viewAll={inboundRoute.path} error={data.inbound.error}>
          <InboundChart days={data.inbound.rows} />
        </DashboardCard>
        <DashboardCard title="Needs attention">
          <AttentionList
            items={[
              { label: 'Pending orders', value: data.pending.total, icon: 'far fa-clock', to: pendingPath },
              { label: 'Unconfirmed receipts', value: data.receiving.total, icon: 'fas fa-adjust', to: receivingPath },
              { label: 'Expired lots', value: data.expired.total, icon: 'fas fa-calendar-times', to: expiredPath },
              {
                label: 'Expired or due in 30 days',
                value: data.dueSoon.total,
                icon: 'fas fa-hourglass-half',
                to: dueSoonPath,
              },
            ]}
          />
        </DashboardCard>
      </div>
      <div className="mt-4 grid gap-4 @4xl:grid-cols-2">
        <DashboardCard title="Stock by days until expiry" viewAll={expiryRoute.path} error={data.stockExpiry.error}>
          <ExpiryChart buckets={data.stockExpiry.rows} />
        </DashboardCard>
        <PanelCard
          title="Lots to use first"
          viewAll={dueSoonPath}
          panel={data.dueSoon}
          columns={['Lot', 'Product', 'Expiry date', 'Quantity']}
          empty="No lots are due in the next 30 days"
        >
          {(lot) => (
            <TableRow key={lot.id}>
              <TableCell className={wrap}><TextLink to={lotPath(lot.id)}>{lot.lotNumber}</TextLink></TableCell>
              <TableCell className={wrap}>{names[lot.productId]}</TableCell>
              <TableCell>{formatExpiry(lot.expiryDate)}</TableCell>
              <TableCell className="text-right">{lot.quantity.toLocaleString('en-GB')}</TableCell>
            </TableRow>
          )}
        </PanelCard>
        <PanelCard
          title="Oldest pending orders"
          viewAll={pendingPath}
          panel={data.pending}
          columns={['Order ID', 'Supplier', 'Created']}
          empty="No pending orders"
        >
          {(order) => (
            <TableRow key={order.id}>
              <TableCell className={wrap}><TextLink to={orderPath(order.id)}>{order.id}</TextLink></TableCell>
              <TableCell className={wrap}>{names[order.supplierId]}</TableCell>
              <TableCell>{formatDateTime(order.createdAt)}</TableCell>
            </TableRow>
          )}
        </PanelCard>
        <PanelCard
          title="Unconfirmed receipts"
          viewAll={receivingPath}
          panel={data.receiving}
          columns={['Order ID', 'Next retry', 'Last error']}
          empty="Every receipt is confirmed"
        >
          {(order) => (
            <TableRow key={order.id}>
              <TableCell className={wrap}><TextLink to={orderPath(order.id)}>{order.id}</TextLink></TableCell>
              <TableCell>{order.nextRetryAt ? formatDateTime(order.nextRetryAt) : 'Needs an admin'}</TableCell>
              <TableCell className={wrap}>{order.lastError ?? '—'}</TableCell>
            </TableRow>
          )}
        </PanelCard>
        <PanelCard
          title="Latest stock movements"
          className="@4xl:col-span-2"
          viewAll={movementsRoute.path}
          panel={data.movements}
          columns={['Lot', 'Product', 'Date', 'Quantity']}
          empty="No stock movements yet"
        >
          {(movement) => (
            <TableRow key={movement.id}>
              <TableCell className={wrap}><TextLink to={lotPath(movement.lotId)}>{movement.lotNumber}</TextLink></TableCell>
              <TableCell className={wrap}>{names[movement.productId]}</TableCell>
              <TableCell>{formatDateTime(movement.createdAt)}</TableCell>
              <TableCell className="text-right"><Quantity movement={movement} /></TableCell>
            </TableRow>
          )}
        </PanelCard>
      </div>
    </div>
  )
}
