import type { ReactNode } from 'react'

interface ListHeadingProps {
  title: string
  /** The number of records with their unit */
  count: string
  children?: ReactNode
}

export function ListHeading({ title, count, children }: ListHeadingProps) {
  return (
    <div className="mb-6 flex flex-wrap items-center gap-x-4 gap-y-1 md:mb-8">
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{title}</h1>
      <span className="text-sm text-muted-foreground md:border-l md:pl-4 md:text-[0.9375rem]">{count}</span>
      {children && <div className="ml-auto">{children}</div>}
    </div>
  )
}
