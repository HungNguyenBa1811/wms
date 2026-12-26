import { products, warehouses, type CatalogField } from '~/modules/catalog'
import { localDay } from '~/shared/format'
import type { Period } from './types'

const DEFAULT_DAYS = 30
const MAX_DAYS = 366
const DAY = 24 * 60 * 60 * 1000

export const warehouseFilter: CatalogField = { name: 'warehouseId', label: 'Warehouse', reference: warehouses }
export const productFilter: CatalogField = { name: 'productId', label: 'Product', reference: products }
export const dateFilter: CatalogField = { name: 'date', label: 'Report date', input: { type: 'date' } }
export const optionalPeriodFilters: CatalogField[] = [
  { name: 'from', label: 'From', input: { type: 'date' } },
  { name: 'to', label: 'To', input: { type: 'date' } },
]
export const periodFilters = optionalPeriodFilters.map((filter) => ({ ...filter, required: true }))

export const recentPeriod = (): Period => ({ from: localDay(1 - DEFAULT_DAYS), to: localDay() })

export function readPeriod(request: Request): Period {
  const { searchParams } = new URL(request.url)
  const recent = recentPeriod()
  return {
    from: searchParams.get('from') || recent.from,
    to: searchParams.get('to') || recent.to,
  }
}

export function checkOrder({ from, to }: Record<string, string>) {
  return { to: from && to && from > to ? 'Must not be before From' : undefined }
}

export function checkPeriod(values: Record<string, string>) {
  const tooLong = (Date.parse(values.to) - Date.parse(values.from)) / DAY >= MAX_DAYS
  return tooLong ? { to: `Choose at most ${MAX_DAYS} days` } : checkOrder(values)
}

export function eachDay({ from, to }: Period) {
  const days: string[] = []
  for (let day = Date.parse(from); day <= Date.parse(to); day += DAY) days.push(new Date(day).toISOString().slice(0, 10))
  return days
}
