import { useLoaderData } from 'react-router'
import { dueSoon, expired, formatExpiry, inventoryLotsRoute, lotsPath, Quantity } from '~/modules/inventory'
import { ordersPath, purchaseOrdersRoute } from '~/modules/purchase-orders'
import { ExpiryChart, expiryRoute, InboundChart, inboundRoute, movementsRoute } from '~/modules/reports'
import { formatDateTime } from '~/shared/format'
import { useLinkFromHere } from '~/shared/navigation'
import { AttentionList } from './AttentionList'
import { DashboardCard } from './DashboardCard'
import { PanelCard } from './PanelCard'
import type { dashboardRoute } from './routes'

export function DashboardPage() {
  const data = useLoaderData<typeof dashboardRoute.loader>()
  const { names } = data
  const linkFromHere = useLinkFromHere()
  const orderPath = (id: string) => linkFromHere(`${purchaseOrdersRoute.path}/${id}`)
  const lotPath = (id: string) => linkFromHere(`${inventoryLotsRoute.path}/${id}`)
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
          name="Product and lot"
          columns={[{ label: 'Expiry date' }, { label: 'Quantity', numeric: true }]}
          empty="No lots are due in the next 30 days"
          itemOf={(lot) => ({
            id: lot.id,
            title: names[lot.productId],
            note: `Lot ${lot.lotNumber}`,
            to: lotPath(lot.id),
            cells: [formatExpiry(lot.expiryDate), lot.quantity.toLocaleString('en-GB')],
          })}
        />
        <PanelCard
          title="Oldest pending orders"
          viewAll={pendingPath}
          panel={data.pending}
          name="Supplier and order"
          columns={[{ label: 'Created' }]}
          empty="No pending orders"
          itemOf={(order) => ({
            id: order.id,
            title: names[order.supplierId],
            note: order.id,
            to: orderPath(order.id),
            cells: [formatDateTime(order.createdAt)],
          })}
        />
        <PanelCard
          title="Unconfirmed receipts"
          viewAll={receivingPath}
          panel={data.receiving}
          name="Supplier and order"
          columns={[{ label: 'Next retry' }, { label: 'Last error' }]}
          empty="Every receipt is confirmed"
          itemOf={(order) => ({
            id: order.id,
            title: names[order.supplierId],
            note: order.id,
            to: orderPath(order.id),
            cells: [order.nextRetryAt ? formatDateTime(order.nextRetryAt) : 'Needs an admin', order.lastError ?? '—'],
          })}
        />
        <PanelCard
          title="Latest stock movements"
          className="@4xl:col-span-2"
          viewAll={movementsRoute.path}
          panel={data.movements}
          name="Product and lot"
          columns={[{ label: 'Date' }, { label: 'Quantity', numeric: true }]}
          empty="No stock movements yet"
          itemOf={(movement) => ({
            id: movement.id,
            title: names[movement.productId],
            note: `Lot ${movement.lotNumber}`,
            to: lotPath(movement.lotId),
            cells: [formatDateTime(movement.createdAt), <Quantity key="quantity" movement={movement} />],
          })}
        />
      </div>
    </div>
  )
}
