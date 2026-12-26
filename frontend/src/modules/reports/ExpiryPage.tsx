import { useLoaderData } from 'react-router'
import { RecordFilters } from '~/modules/catalog'
import { expired, lotsPath } from '~/modules/inventory'
import { TextLink } from '~/shared/navigation'
import { ExpiryChart } from './ExpiryChart'
import { warehouseFilter } from './filters'
import { bucketLabels, count, share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { expiryRoute } from './routes'
import { SummaryTable } from './SummaryTable'

const filters = [warehouseFilter]

export function ExpiryPage() {
  const { data, warehouseId, names } = useLoaderData<typeof expiryRoute.loader>()
  const quantity = sum(data, (row) => row.totalQuantity)
  const lots = sum(data, (row) => row.lotCount)

  return (
    <>
      <ReportHeading title="Expiry">
        Stock on hand by the days left until it expires. A lot can still be used on its expiry date.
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
            name:
              row.bucket === 'EXPIRED' && row.lotCount > 0 && !warehouseId ? (
                <TextLink to={lotsPath(expired())}>{bucketLabels[row.bucket]}</TextLink>
              ) : (
                bucketLabels[row.bucket]
              ),
            figures: [count(row.totalQuantity), count(row.lotCount), share(row.totalQuantity, quantity)],
          }))}
          total={[count(quantity), count(lots), '']}
          empty="No stock"
        />
      </div>
    </>
  )
}
