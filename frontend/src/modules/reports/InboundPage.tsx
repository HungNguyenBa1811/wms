import { useLoaderData } from 'react-router'
import { catalogPath, productFilter, products, RecordFilters, warehouseFilter, warehouses } from '~/modules/catalog'
import { formatDate } from '~/shared/format'
import { useLinkFromHere } from '~/shared/navigation'
import { periodFilter } from './filters'
import { InboundChart } from './InboundChart'
import { count, share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { inboundRoute } from './routes'
import { SummaryTable } from './SummaryTable'
import type { InboundSummary } from './types'

const filters = [periodFilter, warehouseFilter, productFilter]
const columns = ['Quantity', 'Receipt lines', 'Share']
const empty = 'Nothing was received in this period'

export function InboundPage() {
  const { data, period, names } = useLoaderData<typeof inboundRoute.loader>()
  const linkFromHere = useLinkFromHere()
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
      <RecordFilters filters={filters} names={names} defaultPeriod={period} />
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
              name: names[row.key],
              to: linkFromHere(catalogPath(warehouses, row.key)),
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
              name: names[row.key],
              to: linkFromHere(catalogPath(products, row.key)),
              figures: figures(row),
            }))}
            empty={empty}
          />
        </section>
      </div>
    </>
  )
}
