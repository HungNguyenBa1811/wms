import { useLoaderData } from 'react-router'
import { ListHeading, Pager } from '~/shared/lists'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import type { inventoryLotsRoute } from './routes'

export function InventoryLotsPage() {
  const data = useLoaderData<typeof inventoryLotsRoute.loader>()

  return (
    <>
      <ListHeading title="Inventory lots" count={data.totalElements} unit="lot" />
      <Table aria-label="Inventory lots">
        <TableHeader>
          <TableRow>
            <TableHead>Lot number</TableHead>
            <TableHead>Product ID</TableHead>
            <TableHead>Expiry date</TableHead>
            <TableHead className="text-right">Quantity</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.content.length === 0 && (
            <TableRow>
              <TableCell colSpan={4} className="text-center text-muted-foreground">No inventory lots found</TableCell>
            </TableRow>
          )}
          {data.content.map((lot) => (
            <TableRow key={lot.id}>
              <TableCell className="max-w-56 min-w-28 wrap-anywhere whitespace-normal">{lot.lotNumber}</TableCell>
              <TableCell className="max-w-56 min-w-32 wrap-anywhere whitespace-normal">{lot.productId}</TableCell>
              <TableCell>
                {lot.expiryDate
                  ? new Date(lot.expiryDate).toLocaleDateString('en-GB', { dateStyle: 'medium', timeZone: 'UTC' })
                  : 'No expiry date'}
              </TableCell>
              <TableCell className="text-right">{lot.quantity.toLocaleString('en-GB')}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Pager data={data} />
    </>
  )
}
