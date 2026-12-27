import type { ReactNode } from 'react'

interface FormColumnsProps {
  form: ReactNode
  /** Fills the screen when the columns are side by side, and each column scrolls on its own */
  fit?: boolean
  children: ReactNode
}

export function FormColumns({ form, fit, children }: FormColumnsProps) {
  return (
    <div data-fit={fit} className="group @container data-fit:h-full">
      <div className="@3xl:group-data-fit:h-full @3xl:group-data-fit:grid-rows-[minmax(0,1fr)] @3xl:group-data-fit:items-stretch grid max-w-xl items-start gap-10 @3xl:max-w-none @3xl:grid-cols-[20rem_minmax(0,1fr)] @5xl:grid-cols-[26rem_minmax(0,1fr)] @5xl:gap-14">
        {/* The padding keeps focus rings inside the scrolling column */}
        <div className="min-w-0 @3xl:group-data-fit:-mx-1 @3xl:group-data-fit:-mt-1 @3xl:group-data-fit:overflow-y-auto @3xl:group-data-fit:px-1 @3xl:group-data-fit:pt-1 @3xl:group-data-fit:[scrollbar-width:thin]">{form}</div>
        {children}
      </div>
    </div>
  )
}
