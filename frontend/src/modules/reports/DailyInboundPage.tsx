import { useLoaderData } from 'react-router'
import { isAdmin } from '~/modules/auth'
import { productFilter, RecordFilters, warehouseFilter } from '~/modules/catalog'
import { formatDate } from '~/shared/format'
import { ItemTable, ListPage } from '~/shared/lists'
import { optionalPeriodFilter } from './filters'
import { GenerateReport } from './GenerateReport'
import { count } from './numbers'
import { ReportHeading } from './ReportHeading'
import { movementsRoute, type dailyInboundRoute } from './routes'
import type { DailyInbound } from './types'

const filters = [optionalPeriodFilter, warehouseFilter, productFilter]
const columns = [
  { label: 'Warehouse' },
  { label: 'Product' },
  { label: 'Quantity', numeric: true },
  { label: 'Receipt lines', numeric: true },
]

function movementsPath({ reportDate, warehouseId, productId }: DailyInbound) {
  return `${movementsRoute.path}?${new URLSearchParams({ from: reportDate, to: reportDate, warehouseId, productId })}`
}

export function DailyInboundPage() {
  const { data, names } = useLoaderData<typeof dailyInboundRoute.loader>()

  return (
    <ListPage
      data={data}
      header={
        <>
          <ReportHeading title="Daily inbound" action={isAdmin() && <GenerateReport />} />
          <RecordFilters filters={filters} names={names} />
        </>
      }
    >
      <ItemTable
        label="Daily inbound"
        name="Date"
        columns={columns}
        items={data.content.map((row) => ({
          id: `${row.reportDate} ${row.warehouseId} ${row.productId}`,
          title: formatDate(row.reportDate),
          to: movementsPath(row),
          cells: [names[row.warehouseId], names[row.productId], count(row.totalQuantity), count(row.movementCount)],
        }))}
        empty="No figures for these filters"
      />
    </ListPage>
  )
}
