import { redirect } from 'react-router'
import { loadNames, productFilter, warehouseFilter } from '~/modules/catalog'
import type { StockMovement } from '~/modules/inventory'
import { api, ApiError, apiText, loadPage } from '~/shared/api'
import type { Period } from '~/shared/filters'
import { fieldFailure, toFormFailure, type FormFailure } from '~/shared/forms'
import { t } from '~/shared/i18n'
import { eachDay, readPeriod, recentPeriod } from './filters'
import type { Balance, DailyInbound, ExpirySummary, InboundSummary, StockSummary, SupplierPerformance } from './types'

const references = [warehouseFilter, productFilter]

export async function loadDailyInbound(request: Request) {
  const data = await loadPage<DailyInbound>('/reports/daily-inbound', request)
  return { data, names: await loadNames(references, [...data.content, filtersOf(request)], request) }
}

export async function generateDailyInbound(path: string, request: Request): Promise<FormFailure | Response> {
  const date = String((await request.formData()).get('reportDate') ?? '')
  const failure = fieldFailure({ reportDate: date ? undefined : t('reports.dayRequired') })
  if (failure) return failure
  const query = new URLSearchParams({ date })
  try {
    await api<DailyInbound[]>(`/reports/daily-inbound?${query}`, { method: 'POST', returnTo: request.url })
  } catch (error) {
    return toFormFailure(error, t('reports.generateUnknown'))
  }
  return redirect(`${path}?${new URLSearchParams({ from: date, to: date })}`)
}

const summarize = (query: Record<string, string>, request: Request) =>
  api<InboundSummary[]>(`/reports/inbound?${new URLSearchParams(query)}`, optionsOf(request))

async function loadDays(period: Period, request: Request, filters = {}) {
  const days = await summarize({ ...filters, ...period, groupBy: 'DAY' }, request)
  const known = new Map(days.map((day) => [day.key, day]))
  return eachDay(period).map((key) => known.get(key) ?? { key, totalQuantity: 0, movementCount: 0 })
}

export const loadRecentInbound = (request: Request) => loadDays(recentPeriod(), request)

export const loadStockExpiry = (request: Request, warehouseId = '') =>
  api<ExpirySummary[]>(`/reports/expiry?${new URLSearchParams({ warehouseId })}`, optionsOf(request))

export async function loadInbound(request: Request) {
  const period = readPeriod(request)
  const filters = filtersOf(request)
  const [byDay, byWarehouse, byProduct] = await Promise.all([
    loadDays(period, request, filters),
    summarize({ ...filters, ...period, groupBy: 'WAREHOUSE' }, request),
    summarize({ ...filters, ...period, groupBy: 'PRODUCT' }, request),
  ])
  const names = await loadNames(
    references,
    [
      filters,
      ...byWarehouse.map(({ key }) => ({ warehouseId: key })),
      ...byProduct.map(({ key }) => ({ productId: key })),
    ],
    request,
  )
  return { data: { byDay, byWarehouse, byProduct }, period, names }
}

export async function loadExpiry(request: Request) {
  const { warehouseId = '' } = filtersOf(request)
  const data = await loadStockExpiry(request, warehouseId)
  return { data, warehouseId, names: await loadNames(references, [{ warehouseId }], request) }
}

export async function loadStock(request: Request) {
  const { productId = '' } = filtersOf(request)
  const data = await api<StockSummary[]>(`/reports/stock-summary?${new URLSearchParams({ productId })}`, optionsOf(request))
  return { data, names: await loadNames(references, [...data, { productId }], request) }
}

export async function loadBalances(request: Request) {
  const data = await loadPage<Balance>('/inventory', request)
  return { data, names: await loadNames(references, [...data.content, filtersOf(request)], request) }
}

export async function loadSuppliers(request: Request) {
  const period = readPeriod(request)
  const path = `/purchase-orders/reports/suppliers?${new URLSearchParams({ ...period })}`
  return { data: await api<SupplierPerformance[]>(path, optionsOf(request)), period }
}

export async function loadMovements(request: Request) {
  const data = await loadPage<StockMovement>('/stock-movements', request)
  return { data, names: await loadNames(references, [...data.content, filtersOf(request)], request) }
}

export async function loadMovementsCsv(request: Request): Promise<{ csv?: string; error?: string }> {
  try {
    const path = `/stock-movements/export${new URL(request.url).search}`
    return { csv: await apiText(path, { signal: request.signal, returnTo: location.href }) }
  } catch (error) {
    if (!(error instanceof ApiError)) throw error
    return { error: error.message }
  }
}

const filtersOf = (request: Request): Record<string, string> => Object.fromEntries(new URL(request.url).searchParams)
const optionsOf = (request: Request) => ({ signal: request.signal, returnTo: request.url })
