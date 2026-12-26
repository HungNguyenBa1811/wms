import type { ReactNode } from 'react'
import { EmptyRow } from '~/shared/lists'
import { Table, TableBody, TableCell, TableFooter, TableHead, TableHeader, TableRow } from '~/shared/ui'

interface SummaryTableProps {
  title: string
  name: string
  /** Column titles, in the order of each row's figures */
  figures: string[]
  rows: { id: string; name: ReactNode; figures: string[] }[]
  total?: string[]
  empty: string
}

export function SummaryTable({ title, name, figures, rows, total, empty }: SummaryTableProps) {
  const cells = (values: string[]) =>
    values.map((value, index) => <TableCell key={figures[index]} className="text-right">{value}</TableCell>)

  return (
    <Table aria-label={title}>
      <TableHeader>
        <TableRow>
          <TableHead>{name}</TableHead>
          {figures.map((figure) => <TableHead key={figure} className="text-right">{figure}</TableHead>)}
        </TableRow>
      </TableHeader>
      <TableBody>
        {rows.length === 0 && <EmptyRow columns={figures.length + 1}>{empty}</EmptyRow>}
        {rows.map((row) => (
          <TableRow key={row.id}>
            <TableCell className="min-w-32 py-2 wrap-anywhere whitespace-normal">{row.name}</TableCell>
            {cells(row.figures)}
          </TableRow>
        ))}
      </TableBody>
      {total && rows.length > 0 && (
        <TableFooter>
          <TableRow>
            <TableCell>Total</TableCell>
            {cells(total)}
          </TableRow>
        </TableFooter>
      )}
    </Table>
  )
}
