import { useLoaderData } from 'react-router'
import { catalogPath, RecordFilters, suppliers } from '~/modules/catalog'
import { formatMoney, formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { useLinkFromHere } from '~/shared/navigation'
import { periodFilter } from './filters'
import { leadTime, share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { suppliersRoute } from './routes'
import { SummaryTable } from './SummaryTable'

const filters = [periodFilter]

export function SuppliersPage() {
  const { t } = useTranslation()
  const { data, period } = useLoaderData<typeof suppliersRoute.loader>()
  const linkFromHere = useLinkFromHere()
  const orders = sum(data, (row) => row.orderCount)
  const received = sum(data, (row) => row.receivedCount)

  return (
    <>
      <ReportHeading title={t('reports.suppliers')}>{t('reports.suppliersNote')}</ReportHeading>
      <RecordFilters filters={filters} names={{}} defaultPeriod={period} />
      <SummaryTable
        title={t('reports.suppliers')}
        name={t('fields.supplierId')}
        figures={[
          t('reports.orders'),
          t('reports.received'),
          t('reports.receivedShare'),
          t('reports.orderValue'),
          t('reports.leadTime'),
        ]}
        rows={data.map((row) => ({
          id: row.supplierId,
          name: row.supplierName,
          to: linkFromHere(catalogPath(suppliers, row.supplierId)),
          figures: [
            formatNumber(row.orderCount),
            formatNumber(row.receivedCount),
            share(row.receivedCount, row.orderCount),
            formatMoney(row.orderValue),
            leadTime(row.averageLeadTimeHours),
          ],
        }))}
        total={[
          formatNumber(orders),
          formatNumber(received),
          share(received, orders),
          formatMoney(sum(data, (row) => row.orderValue)),
          '',
        ]}
        empty={t('reports.suppliersEmpty')}
      />
    </>
  )
}
