import { useLoaderData } from 'react-router'
import { RecordFilters, warehouseFilter } from '~/modules/catalog'
import { expired, lotsPath } from '~/modules/inventory'
import { formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { ExpiryChart } from './ExpiryChart'
import { share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { expiryRoute } from './routes'
import { SummaryTable } from './SummaryTable'

const filters = [warehouseFilter]

export function ExpiryPage() {
  const { t } = useTranslation()
  const { data, warehouseId, names } = useLoaderData<typeof expiryRoute.loader>()
  const expiredPath = lotsPath(expired()) + (warehouseId && `&warehouseId=${warehouseId}`)
  const quantity = sum(data, (row) => row.totalQuantity)
  const lots = sum(data, (row) => row.lotCount)

  return (
    <>
      <ReportHeading title={t('reports.expiry')}>{t('reports.expiryNote')}</ReportHeading>
      <RecordFilters filters={filters} names={names} />
      <ExpiryChart buckets={data} />
      <div className="mt-8">
        <SummaryTable
          title={t('reports.expiryTable')}
          name={t('reports.daysLeft')}
          figures={[t('fields.quantity'), t('fields.lots'), t('fields.share')]}
          rows={data.map((row) => ({
            id: row.bucket,
            name: t(`reports.buckets.${row.bucket}`),
            to: row.bucket === 'EXPIRED' && row.lotCount > 0 ? expiredPath : undefined,
            figures: [formatNumber(row.totalQuantity), formatNumber(row.lotCount), share(row.totalQuantity, quantity)],
          }))}
          total={[formatNumber(quantity), formatNumber(lots), '']}
          empty={t('reports.expiryEmpty')}
        />
      </div>
    </>
  )
}
