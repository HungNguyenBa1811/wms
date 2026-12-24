import { useLoaderData } from 'react-router'
import { Pager } from '~/components/Pager'
import { Badge } from '~/components/ui/badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/components/ui/table'
import type { Page, PurchaseOrder, PurchaseOrderStatus } from '~/types'

const statusLabel: Record<PurchaseOrderStatus, string> = {
  PENDING: 'Chờ nhận',
  RECEIVING: 'Chờ xác nhận',
  RECEIVED: 'Đã nhận',
}

export function PurchaseOrdersPage() {
  const data = useLoaderData<Page<PurchaseOrder>>()

  return (
    <>
      <h1 className="mb-4 text-xl font-semibold">Đơn nhập hàng</h1>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Mã đơn</TableHead>
            <TableHead>Trạng thái</TableHead>
            <TableHead>Số mặt hàng</TableHead>
            <TableHead>Người tạo</TableHead>
            <TableHead>Ngày tạo</TableHead>
            <TableHead>Người nhận</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.content.map((order) => (
            <TableRow key={order.id}>
              <TableCell>{order.id}</TableCell>
              <TableCell>
                <Badge variant="outline">{statusLabel[order.status]}</Badge>
              </TableCell>
              <TableCell>{order.items.length}</TableCell>
              <TableCell>{order.createdBy}</TableCell>
              <TableCell>{new Date(order.createdAt).toLocaleString('vi-VN')}</TableCell>
              <TableCell>{order.receivedBy?.username}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Pager data={data} />
    </>
  )
}
