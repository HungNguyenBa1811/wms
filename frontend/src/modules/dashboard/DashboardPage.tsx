import { useLoaderData } from 'react-router'
import { dueSoon, expired, formatExpiry, inventoryLotsRoute, lotsPath, Quantity } from '~/modules/inventory'
import { ordersPath, purchaseOrdersRoute } from '~/modules/purchase-orders'
import { ExpiryChart, expiryRoute, InboundChart, inboundRoute, movementsRoute } from '~/modules/reports'
import { formatDateTime, formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { useLinkFromHere } from '~/shared/navigation'
import { AttentionList } from './AttentionList'
import { DashboardCard } from './DashboardCard'
import { PanelCard } from './PanelCard'
import type { dashboardRoute } from './routes'

export function DashboardPage() {
  const { t } = useTranslation()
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
      <h1 className="m-0 mb-6 text-2xl font-bold tracking-tight md:mb-8 md:text-[2rem] md:leading-10">{t('nav.dashboard')}</h1>
      <div className="grid gap-4 @4xl:grid-cols-[minmax(0,1fr)_20rem]">
        <DashboardCard title={t('dashboard.receivedRecently')} viewAll={inboundRoute.path} error={data.inbound.error}>
          <InboundChart days={data.inbound.rows} />
        </DashboardCard>
        <DashboardCard title={t('dashboard.attention')}>
          <AttentionList
            items={[
              { label: t('dashboard.pendingOrders'), value: data.pending.total, icon: 'far fa-clock', to: pendingPath },
              {
                label: t('dashboard.unconfirmed'),
                value: data.receiving.total,
                icon: 'fas fa-adjust',
                to: receivingPath,
              },
              {
                label: t('dashboard.expiredLots'),
                value: data.expired.total,
                icon: 'fas fa-calendar-times',
                to: expiredPath,
              },
              {
                label: t('dashboard.dueSoon'),
                value: data.dueSoon.total,
                icon: 'fas fa-hourglass-half',
                to: dueSoonPath,
              },
            ]}
          />
        </DashboardCard>
      </div>
      <div className="mt-4 grid gap-4 @4xl:grid-cols-2">
        <DashboardCard title={t('dashboard.stockByExpiry')} viewAll={expiryRoute.path} error={data.stockExpiry.error}>
          <ExpiryChart buckets={data.stockExpiry.rows} />
        </DashboardCard>
        <PanelCard
          title={t('dashboard.useFirst')}
          viewAll={dueSoonPath}
          panel={data.dueSoon}
          name={t('fields.productAndLot')}
          columns={[{ label: t('fields.expiryDate') }, { label: t('fields.quantity'), numeric: true }]}
          empty={t('dashboard.useFirstEmpty')}
          itemOf={(lot) => ({
            id: lot.id,
            title: names[lot.productId],
            note: t('lots.lot', { number: lot.lotNumber }),
            to: lotPath(lot.id),
            cells: [formatExpiry(lot.expiryDate), formatNumber(lot.quantity)],
          })}
        />
        <PanelCard
          title={t('dashboard.oldestPending')}
          viewAll={pendingPath}
          panel={data.pending}
          name={t('fields.supplierAndOrder')}
          columns={[{ label: t('fields.created') }]}
          empty={t('dashboard.oldestPendingEmpty')}
          itemOf={(order) => ({
            id: order.id,
            title: names[order.supplierId],
            note: order.id,
            to: orderPath(order.id),
            cells: [formatDateTime(order.createdAt)],
          })}
        />
        <PanelCard
          title={t('dashboard.unconfirmed')}
          viewAll={receivingPath}
          panel={data.receiving}
          name={t('fields.supplierAndOrder')}
          columns={[{ label: t('dashboard.nextRetry') }, { label: t('dashboard.lastError') }]}
          empty={t('dashboard.unconfirmedEmpty')}
          itemOf={(order) => ({
            id: order.id,
            title: names[order.supplierId],
            note: order.id,
            to: orderPath(order.id),
            cells: [
              order.nextRetryAt ? formatDateTime(order.nextRetryAt) : t('dashboard.needsAdmin'),
              order.lastError ?? '—',
            ],
          })}
        />
        <PanelCard
          title={t('dashboard.latestMovements')}
          className="@4xl:col-span-2"
          viewAll={movementsRoute.path}
          panel={data.movements}
          name={t('fields.productAndLot')}
          columns={[{ label: t('fields.date') }, { label: t('fields.quantity'), numeric: true }]}
          empty={t('dashboard.latestMovementsEmpty')}
          itemOf={(movement) => ({
            id: movement.id,
            title: names[movement.productId],
            note: t('lots.lot', { number: movement.lotNumber }),
            to: linkFromHere(`${movementsRoute.path}/${movement.id}`),
            cells: [formatDateTime(movement.createdAt), <Quantity key="quantity" movement={movement} />],
          })}
        />
      </div>
    </div>
  )
}
