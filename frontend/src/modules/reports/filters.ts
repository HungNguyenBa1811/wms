import type { Filter } from '~/modules/catalog'
import type { Period } from '~/shared/filters'
import { localDay } from '~/shared/format'

const DEFAULT_DAYS = 30
const DAY = 24 * 60 * 60 * 1000

export const periodFilter: Filter = { type: 'period', name: 'period', label: 'fields.period' }
export const optionalPeriodFilter: Filter = { ...periodFilter, empty: 'filters.anyDate' }

export const recentPeriod = (): Period => ({ from: localDay(1 - DEFAULT_DAYS), to: localDay() })

export function readPeriod(request: Request): Period {
  const { searchParams } = new URL(request.url)
  const recent = recentPeriod()
  return {
    from: searchParams.get('from') || recent.from,
    to: searchParams.get('to') || recent.to,
  }
}

export function eachDay({ from, to }: Period) {
  const days: string[] = []
  for (let day = Date.parse(from); day <= Date.parse(to); day += DAY) days.push(new Date(day).toISOString().slice(0, 10))
  return days
}
