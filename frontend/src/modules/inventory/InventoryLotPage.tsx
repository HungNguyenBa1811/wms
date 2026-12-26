import { useLoaderData, useLocation } from 'react-router'
import { products, RecordLink, warehouses } from '~/modules/catalog'
import { formatDateTime } from '~/shared/format'
import { Detail, DetailList, EmptyRow } from '~/shared/lists'
import { BackLink } from '~/shared/navigation'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { formatExpiry } from './expiry'
import { Quantity } from './Quantity'
import { inventoryLotsRoute, type inventoryLotRoute } from './routes'

export function InventoryLotPage() {
  const { lot, movements, names } = useLoaderData<typeof inventoryLotRoute.loader>()
  const { search } = useLocation()

  return (
    <div className="max-w-4xl">
      <BackLink to={inventoryLotsRoute.path + search}>Back to inventory lots</BackLink>
      <h1 className="m-0 text-2xl font-bold tracking-tight wrap-anywhere md:text-[2rem] md:leading-10">
        Lot {lot.lotNumber}
      </h1>
      <DetailList>
        <Detail label="Product"><RecordLink resource={products} id={lot.productId} names={names} /></Detail>
        <Detail label="Warehouse"><RecordLink resource={warehouses} id={lot.warehouseId} names={names} /></Detail>
        <Detail label="Quantity">{lot.quantity.toLocaleString('en-GB')}</Detail>
        <Detail label="Expiry date">{formatExpiry(lot.expiryDate)}</Detail>
        <Detail label="First received">
          {formatDateTime(lot.createdAt)}
          {lot.createdBy && ` by ${lot.createdBy}`}
        </Detail>
      </DetailList>
      <h2 className="mt-8 mb-4 text-lg font-semibold">
        Stock movements
        {movements.totalElements > movements.content.length && (
          <span className="ml-3 text-sm font-normal text-muted-foreground">
            Latest {movements.content.length} of {movements.totalElements.toLocaleString('en-GB')}
          </span>
        )}
      </h2>
      <Table aria-label="Stock movements">
        <TableHeader>
          <TableRow>
            <TableHead>Date</TableHead>
            <TableHead className="text-right">Quantity</TableHead>
            <TableHead>Reason</TableHead>
            <TableHead>By</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {movements.content.length === 0 && <EmptyRow columns={4}>No stock movements found</EmptyRow>}
          {movements.content.map((movement) => (
            <TableRow key={movement.id}>
              <TableCell>{formatDateTime(movement.createdAt)}</TableCell>
              <TableCell className="text-right"><Quantity movement={movement} /></TableCell>
              <TableCell className="min-w-48 wrap-anywhere whitespace-normal">{movement.reason}</TableCell>
              <TableCell>{movement.createdBy ?? '—'}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  )
}
