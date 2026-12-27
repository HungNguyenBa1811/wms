import { dayOf, formatDate, localDay } from '~/shared/format'
import { t } from '~/shared/i18n'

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
    { label: t('filters.today'), from: today, to: today },
    { label: t('filters.yesterday'), from: localDay(-1), to: localDay(-1) },
    { label: t('filters.last7Days'), from: localDay(-6), to: today },
    { label: t('filters.last30Days'), from: localDay(-29), to: today },
    { label: t('filters.thisMonth'), from: dayOf(monthStart(0)), to: today },
    { label: t('filters.lastMonth'), from: dayOf(monthStart(-1)), to: dayOf(lastMonthEnd) },
  ]
}

export function periodLabel({ from, to }: Period) {
  const preset = presets().find((item) => item.from === from && item.to === to)
  if (preset) return preset.label
  if (!to) return t('filters.from', { from: formatDate(from) })
  if (!from) return t('filters.until', { to: formatDate(to) })
  if (from === to) return formatDate(from)
  return t('filters.range', { from: formatDate(from), to: formatDate(to) })
}
