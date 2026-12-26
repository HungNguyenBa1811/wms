import type { ReactNode } from 'react'
import { EmptyRow } from '~/shared/lists'
import { Table, TableBody, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { DashboardCard } from './DashboardCard'
import type { Panel } from './types'

interface PanelCardProps<T> {
  title: string
  viewAll: string
  panel: Panel<T>
  columns: string[]
  empty: string
  className?: string
  children: (row: T) => ReactNode
}

export function PanelCard<T>({ title, viewAll, panel, columns, empty, className, children }: PanelCardProps<T>) {
  return (
    <DashboardCard title={title} viewAll={viewAll} error={panel.error} className={className}>
      <Table aria-label={title} className="md:text-sm">
        <TableHeader>
          <TableRow>
            {columns.map((column) => (
              <TableHead key={column} className={column === 'Quantity' ? 'text-right' : undefined}>{column}</TableHead>
            ))}
          </TableRow>
        </TableHeader>
        <TableBody>
          {panel.rows.length === 0 && <EmptyRow columns={columns.length}>{empty}</EmptyRow>}
          {panel.rows.map(children)}
        </TableBody>
      </Table>
    </DashboardCard>
  )
}
