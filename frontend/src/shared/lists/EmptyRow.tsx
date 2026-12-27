import { TableCell, TableRow } from '~/shared/ui'

export function EmptyRow({ columns, children }: { columns: number; children: string }) {
  return (
    <TableRow>
      <TableCell colSpan={columns} className="text-center whitespace-normal text-muted-foreground">{children}</TableCell>
    </TableRow>
  )
}
