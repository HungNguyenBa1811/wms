import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { useTranslation } from '~/shared/i18n'
import { Table, TableBody, TableCell, TableFooter, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { EmptyRow } from './EmptyRow'

export interface Column {
  label: string
  numeric?: boolean
}

export interface Item {
  id: string
  title: string
  /** A code, number or ID below the title */
  note?: string
  /** Opened by a click anywhere on the row */
  to?: string
  /** One value per column, in the same order */
  cells: ReactNode[]
}

interface ItemTableProps {
  label: string
  /** Heading above the titles */
  name: string
  columns: Column[]
  items: Item[]
  total?: ReactNode[]
  empty: string
}

/** A table where there is room for columns, and a list of items in a narrow container */
export function ItemTable({ label, name, columns, items, total, empty }: ItemTableProps) {
  const { t } = useTranslation()
  const opens = items.some((item) => item.to)

  function row({ id, title, note, to, cells }: Item) {
    return (
      <TableRow
        key={id}
        role="row"
        className={`group relative @max-lg:flex @max-lg:flex-wrap @max-lg:gap-x-4 @max-lg:gap-y-1 @max-lg:py-3 @max-lg:compact:gap-y-0 @max-lg:compact:py-1.5 ${to ? '' : 'hover:bg-transparent'}`}
      >
        <TableCell
          role="cell"
          className="min-w-40 py-2.5 @lg:compact:h-9 @lg:compact:py-1 wrap-anywhere whitespace-normal @max-lg:h-auto @max-lg:w-full @max-lg:py-0 @max-lg:pr-9"
        >
          {to ? (
            <Link
              to={to}
              className="outline-none after:absolute after:inset-0 focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-ring"
            >
              {title}
            </Link>
          ) : (
            title
          )}
          {note && <span className="block text-[0.8125rem] font-normal text-muted-foreground">{note}</span>}
        </TableCell>
        {cells.map((cell, index) => {
          const column = columns[index]
          return (
            <TableCell
              key={column.label}
              role="cell"
              className={`max-w-72 min-w-24 py-2.5 @lg:compact:h-9 @lg:compact:py-1 wrap-anywhere whitespace-normal ${cell === '' ? '@max-lg:hidden' : '@max-lg:flex'} @max-lg:h-auto @max-lg:max-w-full @max-lg:min-w-0 @max-lg:items-baseline @max-lg:gap-1.5 @max-lg:py-0 @max-lg:pr-0 @max-lg:text-[0.8125rem] ${column.numeric ? '@lg:text-right' : ''}`}
            >
              <span className="shrink-0 text-muted-foreground @lg:hidden">{column.label}</span>
              {cell}
            </TableCell>
          )
        })}
        {opens && (
          <TableCell aria-hidden className="w-10 @lg:compact:h-9 text-right text-muted-foreground @max-lg:absolute @max-lg:top-3 @max-lg:right-0 @max-lg:h-auto @max-lg:w-auto">
            {to && <i className="fas fa-chevron-right text-xs transition-transform group-hover:translate-x-0.5" />}
          </TableCell>
        )}
      </TableRow>
    )
  }

  // The explicit roles keep the table readable to assistive technology when CSS turns it into a list
  return (
    <div className="@container flex min-h-0 flex-col">
      <Table role="table" aria-label={label} className="@max-lg:block">
        <TableHeader role="rowgroup" className="@max-lg:sr-only">
          <TableRow role="row">
            <TableHead role="columnheader">{name}</TableHead>
            {columns.map((column) => (
              <TableHead key={column.label} role="columnheader" className={column.numeric ? 'text-right' : undefined}>
                {column.label}
              </TableHead>
            ))}
            {opens && <TableHead aria-hidden />}
          </TableRow>
        </TableHeader>
        <TableBody role="rowgroup" className="@max-lg:block">
          {items.length === 0 && <EmptyRow columns={columns.length + 1}>{empty}</EmptyRow>}
          {items.map(row)}
        </TableBody>
        {total && items.length > 0 && (
          <TableFooter role="rowgroup" className="@max-lg:block">
            {row({ id: 'total', title: t('common.total'), cells: total })}
          </TableFooter>
        )}
      </Table>
    </div>
  )
}
