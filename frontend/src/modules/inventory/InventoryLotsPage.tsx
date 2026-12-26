import { useLoaderData, useLocation, useSearchParams } from 'react-router'
import { EmptyRow, ListHeading, Pager } from '~/shared/lists'
import { TextLink } from '~/shared/navigation'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { dueSoon, expired, formatExpiry } from './expiry'
import type { inventoryLotsRoute } from './routes'

function titleFor(expiryBefore: string | null) {
  if (expiryBefore === expired()) return 'Expired lots'
  if (expiryBefore === dueSoon()) return 'Lots expired or due in 30 days'
  return expiryBefore ? `Lots expiring before ${formatExpiry(expiryBefore)}` : 'Inventory lots'
}

export function InventoryLotsPage() {
  const data = useLoaderData<typeof inventoryLotsRoute.loader>()
  const { pathname, search } = useLocation()
  const title = titleFor(useSearchParams()[0].get('expiryBefore'))

  return (
    <>
      <ListHeading title={title} count={data.totalElements} unit="lot" />
      <Table aria-label={title}>
        <TableHeader>
          <TableRow>
            <TableHead>Lot number</TableHead>
            <TableHead>Product ID</TableHead>
            <TableHead>Expiry date</TableHead>
            <TableHead className="text-right">Quantity</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.content.length === 0 && <EmptyRow columns={4}>No inventory lots found</EmptyRow>}
          {data.content.map((lot) => (
            <TableRow key={lot.id}>
              <TableCell className="max-w-56 min-w-28 wrap-anywhere whitespace-normal">
                <TextLink to={`${pathname}/${lot.id}${search}`}>{lot.lotNumber}</TextLink>
              </TableCell>
              <TableCell className="max-w-56 min-w-32 wrap-anywhere whitespace-normal">{lot.productId}</TableCell>
              <TableCell>{formatExpiry(lot.expiryDate)}</TableCell>
              <TableCell className="text-right">{lot.quantity.toLocaleString('en-GB')}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Pager data={data} />
    </>
  )
}
