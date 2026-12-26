import type { ReactNode } from 'react'

export function DetailList({ children }: { children: ReactNode }) {
  return <dl className="my-6 border-t">{children}</dl>
}

export function Detail({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid gap-x-6 gap-y-1 border-b py-3 sm:grid-cols-[10rem_1fr]">
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="m-0 wrap-anywhere">{children}</dd>
    </div>
  )
}
