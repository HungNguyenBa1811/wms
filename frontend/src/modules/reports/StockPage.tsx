import { useLoaderData } from 'react-router'
import { RecordFilters, RecordLink, warehouses } from '~/modules/catalog'
import { productFilter } from './filters'
import { count, share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { stockRoute } from './routes'
import { SummaryTable } from './SummaryTable'

const filters = [productFilter]

export function StockPage() {
  const { data, names } = useLoaderData<typeof stockRoute.loader>()
  const quantity = sum(data, (row) => row.totalQuantity)
  const lots = sum(data, (row) => row.lotCount)

  return (
    <>
      <ReportHeading title="Stock by warehouse">Stock on hand now. Warehouses without stock are not listed.</ReportHeading>
      <RecordFilters filters={filters} names={names} />
      <SummaryTable
        title="Stock by warehouse"
        name="Warehouse"
        figures={['Quantity', 'Products', 'Lots', 'Share']}
        rows={data.map((row) => ({
          id: row.warehouseId,
          name: <RecordLink resource={warehouses} id={row.warehouseId} names={names} />,
          figures: [
            count(row.totalQuantity),
            count(row.productCount),
            count(row.lotCount),
            share(row.totalQuantity, quantity),
          ],
        }))}
        total={[count(quantity), '', count(lots), '']}
        empty="No stock found"
      />
    </>
  )
}
