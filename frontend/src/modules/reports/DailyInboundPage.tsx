import { useLoaderData } from 'react-router'
import { can } from '~/modules/auth'
import { productFilter, RecordFilters, warehouseFilter } from '~/modules/catalog'
import { formatDate, formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { ItemTable, ListPage } from '~/shared/lists'
import { optionalPeriodFilter } from './filters'
import { GenerateReport } from './GenerateReport'
import { ReportHeading } from './ReportHeading'
import { movementsRoute, type dailyInboundRoute } from './routes'
import type { DailyInbound } from './types'

const filters = [optionalPeriodFilter, warehouseFilter, productFilter]

function movementsPath({ reportDate, warehouseId, productId }: DailyInbound) {
  return `${movementsRoute.path}?${new URLSearchParams({ from: reportDate, to: reportDate, warehouseId, productId })}`
}

export function DailyInboundPage() {
  const { t } = useTranslation()
  const { data, names } = useLoaderData<typeof dailyInboundRoute.loader>()
  const columns = [
    { label: t('fields.warehouseId') },
    { label: t('fields.productId') },
    { label: t('fields.quantity'), numeric: true },
    { label: t('fields.receiptLines'), numeric: true },
  ]

  return (
    <ListPage
      data={data}
      header={
        <>
          <ReportHeading title={t('reports.dailyInbound')} action={can('manage') && <GenerateReport />} />
          <RecordFilters filters={filters} names={names} />
        </>
      }
    >
      <ItemTable
        label={t('reports.dailyInbound')}
        name={t('fields.date')}
        columns={columns}
        items={data.content.map((row) => ({
          id: `${row.reportDate} ${row.warehouseId} ${row.productId}`,
          title: formatDate(row.reportDate),
          to: movementsPath(row),
          cells: [
            names[row.warehouseId],
            names[row.productId],
            formatNumber(row.totalQuantity),
            formatNumber(row.movementCount),
          ],
        }))}
        empty={t('reports.dailyInboundEmpty')}
      />
    </ListPage>
  )
}
