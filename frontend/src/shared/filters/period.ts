import { dayOf, formatDate, localDay } from '~/shared/format'

/** First and last day, both included. An empty day leaves that side open. */
export type Period = { from: string; to: string }

export const MAX_DAYS = 366

function monthStart(offset: number) {
  const today = new Date()
  return new Date(today.getFullYear(), today.getMonth() + offset, 1)
}

export function presets(): (Period & { label: string })[] {
  const today = localDay()
  const lastMonthEnd = monthStart(0)
  lastMonthEnd.setDate(0)
  return [
    { label: 'Today', from: today, to: today },
    { label: 'Yesterday', from: localDay(-1), to: localDay(-1) },
    { label: 'Last 7 days', from: localDay(-6), to: today },
    { label: 'Last 30 days', from: localDay(-29), to: today },
    { label: 'This month', from: dayOf(monthStart(0)), to: today },
    { label: 'Last month', from: dayOf(monthStart(-1)), to: dayOf(lastMonthEnd) },
  ]
}

export function periodLabel({ from, to }: Period) {
  const preset = presets().find((item) => item.from === from && item.to === to)
  if (preset) return preset.label
  if (!to) return `From ${formatDate(from)}`
  if (!from) return `Until ${formatDate(to)}`
  return from === to ? formatDate(from) : `${formatDate(from)} to ${formatDate(to)}`
}
