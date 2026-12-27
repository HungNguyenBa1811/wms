import { ItemTable, type Item } from '~/shared/lists'

interface SummaryTableProps {
  title: string
  name: string
  /** Column titles, in the order of each row's figures */
  figures: string[]
  rows: (Pick<Item, 'id' | 'to'> & { name: string; figures: string[] })[]
  total?: string[]
  empty: string
}

export function SummaryTable({ title, name, figures, rows, total, empty }: SummaryTableProps) {
  return (
    <ItemTable
      label={title}
      name={name}
      columns={figures.map((label) => ({ label, numeric: true }))}
      items={rows.map((row) => ({ id: row.id, title: row.name, to: row.to, cells: row.figures }))}
      total={total}
      empty={empty}
    />
  )
}
