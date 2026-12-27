import { ItemTable, type Column, type Item } from '~/shared/lists'
import { DashboardCard } from './DashboardCard'
import type { Panel } from './types'

interface PanelCardProps<T> {
  title: string
  viewAll: string
  panel: Panel<T>
  name: string
  columns: Column[]
  empty: string
  className?: string
  itemOf: (row: T) => Item
}

export function PanelCard<T>({ title, viewAll, panel, name, columns, empty, className, itemOf }: PanelCardProps<T>) {
  return (
    <DashboardCard title={title} viewAll={viewAll} error={panel.error} className={className}>
      <ItemTable label={title} name={name} columns={columns} items={panel.rows.map(itemOf)} empty={empty} />
    </DashboardCard>
  )
}
