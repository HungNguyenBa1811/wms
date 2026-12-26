import type { ReactNode } from 'react'

export function ReportHeading({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="mb-6 md:mb-8">
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{title}</h1>
      <p className="mt-1 mb-0 max-w-prose text-sm text-muted-foreground">{children}</p>
    </div>
  )
}
