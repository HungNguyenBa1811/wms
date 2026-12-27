import { useLoaderData } from 'react-router'
import { RecordFilters, warehouseFilter } from '~/modules/catalog'
import { expired, lotsPath } from '~/modules/inventory'
import { ExpiryChart } from './ExpiryChart'
import { bucketLabels, count, share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { expiryRoute } from './routes'
import { SummaryTable } from './SummaryTable'

const filters = [warehouseFilter]

export function ExpiryPage() {
  const { data, warehouseId, names } = useLoaderData<typeof expiryRoute.loader>()
  const expiredPath = lotsPath(expired()) + (warehouseId && `&warehouseId=${warehouseId}`)
  const quantity = sum(data, (row) => row.totalQuantity)
  const lots = sum(data, (row) => row.lotCount)

  return (
    <>
      <ReportHeading title="Expiry">
        Stock is grouped by the days left until it expires, and a lot can still be used on its expiry date.
      </ReportHeading>
      <RecordFilters filters={filters} names={names} />
      <ExpiryChart buckets={data} />
      <div className="mt-8">
        <SummaryTable
          title="Stock by days until expiry"
          name="Days left"
          figures={['Quantity', 'Lots', 'Share']}
          rows={data.map((row) => ({
            id: row.bucket,
            name: bucketLabels[row.bucket],
            to: row.bucket === 'EXPIRED' && row.lotCount > 0 ? expiredPath : undefined,
            figures: [count(row.totalQuantity), count(row.lotCount), share(row.totalQuantity, quantity)],
          }))}
          total={[count(quantity), count(lots), '']}
          empty="No stock"
        />
      </div>
    </>
  )
}
