import { useLoaderData } from 'react-router'
import { products, RecordFilters, RecordLink, warehouses } from '~/modules/catalog'
import { inventoryLotsRoute, Quantity } from '~/modules/inventory'
import { formatDateTime } from '~/shared/format'
import { EmptyRow, ListHeading, Pager } from '~/shared/lists'
import { TextLink } from '~/shared/navigation'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { ExportButton } from './ExportButton'
import { checkOrder, optionalPeriodFilters, productFilter, warehouseFilter } from './filters'
import type { movementsRoute } from './routes'

const filters = [...optionalPeriodFilters, warehouseFilter, productFilter]
const wrap = 'min-w-32 py-2 wrap-anywhere whitespace-normal'

export function MovementsPage() {
  const { data, names } = useLoaderData<typeof movementsRoute.loader>()

  return (
    <>
      <ListHeading title="Stock movements" count={data.totalElements} unit="movement">
        <ExportButton />
      </ListHeading>
      <RecordFilters filters={filters} check={checkOrder} names={names} />
      <Table aria-label="Stock movements">
        <TableHeader>
          <TableRow>
            <TableHead>Date</TableHead>
            <TableHead>Warehouse</TableHead>
            <TableHead>Product</TableHead>
            <TableHead>Lot</TableHead>
            <TableHead className="text-right">Quantity</TableHead>
            <TableHead>Reason</TableHead>
            <TableHead>By</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.content.length === 0 && <EmptyRow columns={7}>No stock movements found</EmptyRow>}
          {data.content.map((movement) => (
            <TableRow key={movement.id}>
              <TableCell>{formatDateTime(movement.createdAt)}</TableCell>
              <TableCell className={wrap}><RecordLink resource={warehouses} id={movement.warehouseId} names={names} /></TableCell>
              <TableCell className={wrap}><RecordLink resource={products} id={movement.productId} names={names} /></TableCell>
              <TableCell className={wrap}>
                <TextLink to={`${inventoryLotsRoute.path}/${movement.lotId}`}>{movement.lotNumber}</TextLink>
              </TableCell>
              <TableCell className="text-right"><Quantity movement={movement} /></TableCell>
              <TableCell className="min-w-48 py-2 wrap-anywhere whitespace-normal">{movement.reason}</TableCell>
              <TableCell>{movement.createdBy ?? '—'}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Pager data={data} />
    </>
  )
}
