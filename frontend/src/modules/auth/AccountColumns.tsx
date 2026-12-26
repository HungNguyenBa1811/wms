import type { ReactNode } from 'react'

export function AccountColumns({ form, children }: { form: ReactNode; children: ReactNode }) {
  return (
    <div className="@container">
      <div className="grid max-w-xl items-start gap-10 @3xl:max-w-none @3xl:grid-cols-[20rem_minmax(0,1fr)] @5xl:grid-cols-[26rem_minmax(0,1fr)] @5xl:gap-14">
        <div className="min-w-0">{form}</div>
        {children}
      </div>
    </div>
  )
}
