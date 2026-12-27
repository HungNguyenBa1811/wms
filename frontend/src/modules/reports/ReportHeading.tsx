import type { ReactNode } from 'react'

export function ReportHeading({ title, action, children }: { title: string; action?: ReactNode; children?: ReactNode }) {
  return (
    <div className="mb-6 flex flex-wrap items-center justify-between gap-x-4 gap-y-3 md:mb-8">
      <div>
        <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{title}</h1>
        {children && <p className="mt-1 mb-0 max-w-prose text-sm text-muted-foreground">{children}</p>}
      </div>
      {action}
    </div>
  )
}
