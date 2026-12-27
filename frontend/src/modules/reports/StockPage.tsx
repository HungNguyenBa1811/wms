import { useLoaderData } from 'react-router'
import { catalogPath, productFilter, RecordFilters, warehouses } from '~/modules/catalog'
import { useLinkFromHere } from '~/shared/navigation'
import { count, share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { stockRoute } from './routes'
import { SummaryTable } from './SummaryTable'

const filters = [productFilter]

export function StockPage() {
  const { data, names } = useLoaderData<typeof stockRoute.loader>()
  const linkFromHere = useLinkFromHere()
  const quantity = sum(data, (row) => row.totalQuantity)
  const lots = sum(data, (row) => row.lotCount)

  return (
    <>
      <ReportHeading title="Stock by warehouse">This is the stock on hand now, without warehouses that have none.</ReportHeading>
      <RecordFilters filters={filters} names={names} />
      <SummaryTable
        title="Stock by warehouse"
        name="Warehouse"
        figures={['Quantity', 'Products', 'Lots', 'Share']}
        rows={data.map((row) => ({
          id: row.warehouseId,
          name: names[row.warehouseId],
          to: linkFromHere(catalogPath(warehouses, row.warehouseId)),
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
