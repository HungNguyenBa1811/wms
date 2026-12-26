import { useLoaderData, useLocation, useSearchParams } from 'react-router'
import { EmptyRow, ListHeading, Pager } from '~/shared/lists'
import { TextLink } from '~/shared/navigation'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { OrderStatus } from './OrderStatus'
import type { purchaseOrdersRoute } from './routes'
import { statuses } from './statuses'
import type { PurchaseOrderStatus } from './types'

export function PurchaseOrdersPage() {
  const data = useLoaderData<typeof purchaseOrdersRoute.loader>()
  const { pathname, search } = useLocation()
  const status = useSearchParams()[0].get('status') as PurchaseOrderStatus | null
  const title = status ? `${statuses[status].label} orders` : 'Purchase orders'

  return (
    <>
      <ListHeading title={title} count={data.totalElements} unit="order" />
      <Table aria-label={title}>
        <TableHeader>
          <TableRow>
            <TableHead>Order ID</TableHead>
            <TableHead>Status</TableHead>
            <TableHead className="text-right md:pr-11">Line items</TableHead>
            <TableHead>Created by</TableHead>
            <TableHead>Created at</TableHead>
            <TableHead>Received by</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.content.length === 0 && <EmptyRow columns={6}>No purchase orders found</EmptyRow>}
          {data.content.map((order) => (
            <TableRow key={order.id}>
              <TableCell className="max-w-52 min-w-28 wrap-anywhere whitespace-normal max-sm:min-w-24 max-sm:px-2">
                <TextLink to={`${pathname}/${order.id}${search}`}>{order.id}</TextLink>
              </TableCell>
              <TableCell className="max-sm:px-2">
                <OrderStatus status={order.status} />
              </TableCell>
              <TableCell className="text-right md:pr-11">{order.items.length}</TableCell>
              <TableCell className="max-w-52 min-w-28 wrap-anywhere whitespace-normal">{order.createdBy ?? '—'}</TableCell>
              <TableCell>{new Date(order.createdAt).toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'medium' })}</TableCell>
              <TableCell className="max-w-44 min-w-28 wrap-anywhere whitespace-normal">
                {order.receivedBy?.username ?? '—'}
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Pager data={data} />
    </>
  )
}
