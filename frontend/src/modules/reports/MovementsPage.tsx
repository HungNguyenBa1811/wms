import { useLoaderData } from 'react-router'
import { productFilter, RecordFilters, warehouseFilter } from '~/modules/catalog'
import { inventoryLotsRoute, Quantity } from '~/modules/inventory'
import { formatDateTime } from '~/shared/format'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import { useLinkFromHere } from '~/shared/navigation'
import { ExportButton } from './ExportButton'
import { optionalPeriodFilter } from './filters'
import type { movementsRoute } from './routes'

const filters = [optionalPeriodFilter, warehouseFilter, productFilter]
const columns = [
  { label: 'Date' },
  { label: 'Warehouse' },
  { label: 'Quantity', numeric: true },
  { label: 'Reason' },
  { label: 'By' },
]

export function MovementsPage() {
  const { data, names } = useLoaderData<typeof movementsRoute.loader>()
  const linkFromHere = useLinkFromHere()

  return (
    <ListPage
      data={data}
      header={
        <>
          <ListHeading title="Stock movements" count={data.totalElements} unit="movement">
            <ExportButton />
          </ListHeading>
          <RecordFilters filters={filters} names={names} />
        </>
      }
    >
      <ItemTable
        label="Stock movements"
        name="Product and lot"
        columns={columns}
        items={data.content.map((movement) => ({
          id: movement.id,
          title: names[movement.productId],
          note: `Lot ${movement.lotNumber}`,
          to: linkFromHere(`${inventoryLotsRoute.path}/${movement.lotId}`),
          cells: [
            formatDateTime(movement.createdAt),
            names[movement.warehouseId],
            <Quantity key="quantity" movement={movement} />,
            movement.reason,
            movement.createdBy ?? '—',
          ],
        }))}
        empty="No stock movements found"
      />
    </ListPage>
  )
}
