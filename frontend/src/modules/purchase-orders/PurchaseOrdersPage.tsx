import { useLoaderData } from 'react-router'
import { ListHeading, Pager } from '~/shared/lists'
import { Badge, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import type { purchaseOrdersRoute } from './routes'
import type { PurchaseOrderStatus } from './types'

const statuses = {
  PENDING: { label: 'Pending', icon: 'far fa-clock', style: 'bg-primary text-primary-foreground' },
  RECEIVING: { label: 'Receiving', icon: 'fas fa-adjust', style: 'border-input' },
  RECEIVED: { label: 'Received', icon: 'fas fa-check', style: 'text-muted-foreground' },
} satisfies Record<PurchaseOrderStatus, { label: string; icon: string; style: string }>

function OrderStatus({ status }: { status: PurchaseOrderStatus }) {
  const { label, icon, style } = statuses[status]
  return (
    <Badge
      variant="ghost"
      title={status === 'RECEIVING' ? 'Awaiting inventory confirmation' : undefined}
      className={`h-7 gap-1.5 rounded-md px-2.5 text-[0.8125rem] max-sm:px-1.5 max-sm:text-xs ${style}`}
    >
      <i className={icon} aria-hidden />
      {label}
    </Badge>
  )
}

export function PurchaseOrdersPage() {
  const data = useLoaderData<typeof purchaseOrdersRoute.loader>()

  return (
    <>
      <ListHeading title="Purchase orders" count={data.totalElements} unit="order" />
      <Table aria-label="Purchase orders">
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
          {data.content.length === 0 && (
            <TableRow>
              <TableCell colSpan={6} className="text-center text-muted-foreground">No purchase orders found</TableCell>
            </TableRow>
          )}
          {data.content.map((order) => (
            <TableRow key={order.id}>
              <TableCell className="max-w-52 min-w-28 wrap-anywhere whitespace-normal max-sm:min-w-24 max-sm:px-2">
                {order.id}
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
