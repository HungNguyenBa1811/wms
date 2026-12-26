import { useLoaderData, useLocation } from 'react-router'
import { products, RecordLink, suppliers, warehouses } from '~/modules/catalog'
import { formatDateTime, formatMoney } from '~/shared/format'
import { Detail, DetailList } from '~/shared/lists'
import { BackLink } from '~/shared/navigation'
import { Table, TableBody, TableCell, TableFooter, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { OrderStatus } from './OrderStatus'
import { ReceiptNotice } from './ReceiptNotice'
import { purchaseOrdersRoute, type purchaseOrderRoute } from './routes'

const event = (at: string, by?: string | null) => (by ? `${formatDateTime(at)} by ${by}` : formatDateTime(at))

export function PurchaseOrderPage() {
  const { order, names } = useLoaderData<typeof purchaseOrderRoute.loader>()
  const { search } = useLocation()
  const total = order.items.reduce((sum, item) => sum + item.quantity * item.unitCost, 0)

  return (
    <div className="max-w-4xl">
      <BackLink to={purchaseOrdersRoute.path + search}>Back to purchase orders</BackLink>
      <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
        <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">Purchase order</h1>
        <OrderStatus status={order.status} />
      </div>
      <ReceiptNotice order={order} />
      <DetailList>
        <Detail label="Order ID">{order.id}</Detail>
        <Detail label="Supplier"><RecordLink resource={suppliers} id={order.supplierId} names={names} /></Detail>
        <Detail label="Warehouse"><RecordLink resource={warehouses} id={order.warehouseId} names={names} /></Detail>
        <Detail label="Created">{event(order.createdAt, order.createdBy)}</Detail>
        <Detail label="Received">
          {order.receivedAt ? event(order.receivedAt, order.receivedBy?.username) : '—'}
        </Detail>
      </DetailList>
      <h2 className="mt-8 mb-4 text-lg font-semibold">Line items</h2>
      <Table aria-label="Line items">
        <TableHeader>
          <TableRow>
            <TableHead>Product</TableHead>
            <TableHead className="text-right">Quantity</TableHead>
            <TableHead className="text-right">Unit cost</TableHead>
            <TableHead className="text-right">Line total</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {order.items.map((item) => (
            <TableRow key={item.id}>
              <TableCell className="min-w-32 wrap-anywhere whitespace-normal">
                <RecordLink resource={products} id={item.productId} names={names} />
              </TableCell>
              <TableCell className="text-right">{item.quantity.toLocaleString('en-GB')}</TableCell>
              <TableCell className="text-right">{formatMoney(item.unitCost)}</TableCell>
              <TableCell className="text-right">{formatMoney(item.quantity * item.unitCost)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
        <TableFooter>
          <TableRow>
            <TableCell colSpan={3}>Total</TableCell>
            <TableCell className="text-right">{formatMoney(total)}</TableCell>
          </TableRow>
        </TableFooter>
      </Table>
    </div>
  )
}
