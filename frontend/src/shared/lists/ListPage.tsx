import type { ReactNode } from 'react'
import { useLocation } from 'react-router'
import type { Page } from '~/shared/api'
import { Pager } from './Pager'

interface ListPageProps {
  /** Heading and filters, always in view */
  header: ReactNode
  data: Page<unknown>
  /** An ItemTable, which scrolls inside the space that is left */
  children: ReactNode
}

/** Fills the screen, so that the pager is always in reach */
export function ListPage({ header, data, children }: ListPageProps) {
  const { search } = useLocation()

  return (
    <div data-fit className="flex h-full flex-col">
      {header}
      {/* The key makes every page of the list start at the top */}
      <div
        key={search}
        className="flex min-h-56 flex-1 flex-col [&_[data-slot=table-container]]:scroll-pt-11 [&_[data-slot=table-container]]:border-b-0 [&_[data-slot=table-container]]:[scrollbar-width:thin] @lg:[&_thead]:sticky @lg:[&_thead]:top-0 @lg:[&_thead]:z-10 @lg:[&_thead]:bg-background @lg:[&_thead]:shadow-[inset_0_-1px_var(--border)]"
      >
        {children}
      </div>
      <Pager data={data} />
    </div>
  )
}
