import { useLoaderData } from 'react-router'
import { catalogPath, RecordFilters, suppliers } from '~/modules/catalog'
import { formatMoney } from '~/shared/format'
import { useLinkFromHere } from '~/shared/navigation'
import { periodFilter } from './filters'
import { count, leadTime, share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { suppliersRoute } from './routes'
import { SummaryTable } from './SummaryTable'

const filters = [periodFilter]

export function SuppliersPage() {
  const { data, period } = useLoaderData<typeof suppliersRoute.loader>()
  const linkFromHere = useLinkFromHere()
  const orders = sum(data, (row) => row.orderCount)
  const received = sum(data, (row) => row.receivedCount)

  return (
    <>
      <ReportHeading title="Supplier performance">
        Lead time runs from creating an order to receiving it and covers received orders only.
      </ReportHeading>
      <RecordFilters filters={filters} names={{}} defaultPeriod={period} />
      <SummaryTable
        title="Supplier performance"
        name="Supplier"
        figures={['Orders', 'Received', 'Received share', 'Order value', 'Average lead time']}
        rows={data.map((row) => ({
          id: row.supplierId,
          name: row.supplierName,
          to: linkFromHere(catalogPath(suppliers, row.supplierId)),
          figures: [
            count(row.orderCount),
            count(row.receivedCount),
            share(row.receivedCount, row.orderCount),
            formatMoney(row.orderValue),
            leadTime(row.averageLeadTimeHours),
          ],
        }))}
        total={[
          count(orders),
          count(received),
          share(received, orders),
          formatMoney(sum(data, (row) => row.orderValue)),
          '',
        ]}
        empty="No orders were created in this period"
      />
    </>
  )
}
