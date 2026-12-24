import { useLoaderData } from 'react-router'
import { Pager } from '~/components/Pager'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/components/ui/table'
import type { InventoryLot, Page } from '~/types'

export function InventoryLotsPage() {
  const data = useLoaderData<Page<InventoryLot>>()

  return (
    <>
      <h1 className="mb-4 text-xl font-semibold">Tồn theo lô</h1>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Số lô</TableHead>
            <TableHead>Mã sản phẩm</TableHead>
            <TableHead>Hạn dùng</TableHead>
            <TableHead className="text-right">Số lượng</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.content.map((lot) => (
            <TableRow key={lot.id}>
              <TableCell>{lot.lotNumber}</TableCell>
              <TableCell>{lot.productId}</TableCell>
              <TableCell>{lot.expiryDate ? new Date(lot.expiryDate).toLocaleDateString('vi-VN') : 'Không có hạn'}</TableCell>
              <TableCell className="text-right">{lot.quantity}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Pager data={data} />
    </>
  )
}
