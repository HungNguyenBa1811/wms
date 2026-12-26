import { useLoaderData } from 'react-router'
import { products, RecordFilters, RecordLink, warehouses } from '~/modules/catalog'
import { formatDate } from '~/shared/format'
import { checkPeriod, periodFilters, productFilter, warehouseFilter } from './filters'
import { InboundChart } from './InboundChart'
import { count, share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { inboundRoute } from './routes'
import { SummaryTable } from './SummaryTable'
import type { InboundSummary } from './types'

const filters = [...periodFilters, warehouseFilter, productFilter]
const columns = ['Quantity', 'Receipt lines', 'Share']
const empty = 'Nothing was received in this period'

export function InboundPage() {
  const { data, period, names } = useLoaderData<typeof inboundRoute.loader>()
  const total = sum(data.byDay, (day) => day.totalQuantity)
  const lines = sum(data.byDay, (day) => day.movementCount)
  const figures = (row: InboundSummary) => [
    count(row.totalQuantity),
    count(row.movementCount),
    share(row.totalQuantity, total),
  ]

  return (
    <>
      <ReportHeading title="Inbound trend">
        {`${count(total)} units in ${count(lines)} receipt lines, ${formatDate(period.from)} to ${formatDate(period.to)}.`}
      </ReportHeading>
      <RecordFilters filters={filters} check={checkPeriod} names={names} defaults={period} />
      <InboundChart days={data.byDay} />
      <details className="mt-4">
        <summary className="w-fit cursor-pointer rounded-sm text-sm font-medium focus-visible:outline-2 focus-visible:outline-ring">
          Figures per day
        </summary>
        <div className="mt-3">
          <SummaryTable
            title="Quantity received per day"
            name="Date"
            figures={columns}
            rows={data.byDay
              .filter((day) => day.movementCount > 0)
              .map((day) => ({ id: day.key, name: formatDate(day.key), figures: figures(day) }))}
            empty={empty}
          />
        </div>
      </details>
      <div className="mt-8 grid items-start gap-8 xl:grid-cols-2">
        <section>
          <h2 className="mt-0 mb-4 text-lg font-semibold">Top 20 warehouses</h2>
          <SummaryTable
            title="Top 20 warehouses"
            name="Warehouse"
            figures={columns}
            rows={data.byWarehouse.map((row) => ({
              id: row.key,
              name: <RecordLink resource={warehouses} id={row.key} names={names} />,
              figures: figures(row),
            }))}
            empty={empty}
          />
        </section>
        <section>
          <h2 className="mt-0 mb-4 text-lg font-semibold">Top 20 products</h2>
          <SummaryTable
            title="Top 20 products"
            name="Product"
            figures={columns}
            rows={data.byProduct.map((row) => ({
              id: row.key,
              name: <RecordLink resource={products} id={row.key} names={names} />,
              figures: figures(row),
            }))}
            empty={empty}
          />
        </section>
      </div>
    </>
  )
}
