import { useLoaderData } from 'react-router'
import { productFilter, RecordFilters, warehouseFilter } from '~/modules/catalog'
import { inventoryLotsRoute, Quantity } from '~/modules/inventory'
import { formatDateTime } from '~/shared/format'
import { ItemTable, ListHeading, Pager } from '~/shared/lists'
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

  return (
    <>
      <ListHeading title="Stock movements" count={data.totalElements} unit="movement">
        <ExportButton />
      </ListHeading>
      <RecordFilters filters={filters} names={names} />
      <ItemTable
        label="Stock movements"
        name="Product and lot"
        columns={columns}
        items={data.content.map((movement) => ({
          id: movement.id,
          title: names[movement.productId],
          note: `Lot ${movement.lotNumber}`,
          to: `${inventoryLotsRoute.path}/${movement.lotId}`,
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
      <Pager data={data} />
    </>
  )
}
