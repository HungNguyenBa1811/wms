import { redirect, replace } from 'react-router'
import { loadNames, lookupLabels, products, supplierFilter, suppliers, warehouseFilter, warehouses } from '~/modules/catalog'
import { api, ApiError, loadPage } from '~/shared/api'
import { formatDate, localDay } from '~/shared/format'
import { checkAmount, fieldFailure, requestKeyHeader, toFormFailure, type FormFailure, type SaveResult } from '~/shared/forms'
import { t, type FieldName } from '~/shared/i18n'
import { checkLines, lineField, readLines, toLinesFailure, type Line } from './lines'
import type { PurchaseOrder } from './types'

const MAX_QUANTITY = 2_147_483_647
const MAX_LOT_NUMBER = 100

export const orderPath = (id: string, ...parts: string[]) =>
  ['/purchase-orders', ...[id, ...parts].map(encodeURIComponent)].join('/')

export async function loadOrders(request: Request) {
  const data = await loadPage<PurchaseOrder>('/purchase-orders', request)
  const chosen = Object.fromEntries(new URL(request.url).searchParams)
  return { data, names: await loadNames([supplierFilter, warehouseFilter], [...data.content, chosen], request) }
}

export const getOrder = (id: string, options: { signal?: AbortSignal; returnTo?: string } = {}) =>
  api<PurchaseOrder>(orderPath(id), options)

export async function loadOrder(id: string, request: Request) {
  const order = await getOrder(id, { signal: request.signal, returnTo: request.url })
  const names = await Promise.all([
    lookupLabels(suppliers, [order.supplierId], request),
    lookupLabels(warehouses, [order.warehouseId], request),
    lookupLabels(products, order.items.map((item) => item.productId), request),
  ])
  return { order, names: Object.assign({}, ...names) as Record<string, string> }
}

/** For a form that only fits a pending order. Runs again after a failed save, so a stale form leads to the order. */
export async function loadPendingOrder(id: string, request: Request) {
  const data = await loadOrder(id, request)
  if (data.order.status !== 'PENDING') throw replace(orderPath(id) + new URL(request.url).search)
  return data
}

export async function createOrder(request: Request): Promise<FormFailure | Response> {
  const form = await request.formData()
  const lines = readLines(form)
  const supplierId = String(form.get('supplierId') ?? '')
  const warehouseId = String(form.get('warehouseId') ?? '')
  const header = fieldFailure({
    supplierId: supplierId ? undefined : required('supplierId'),
    warehouseId: warehouseId ? undefined : required('warehouseId'),
  })
  const items = checkLines(lines, itemCheck())
  if (header || items) return { message: t('form.check'), fields: { ...header?.fields, ...items?.fields } }

  try {
    const order = await post('', { supplierId, warehouseId, items: lines.map(itemOf) }, request, requestKeyHeader(form))
    return redirect(orderPath(order.id) + new URL(request.url).search)
  } catch (error) {
    return toLinesFailure(error, lines, t('orders.createUnknown'))
  }
}

export async function addItem(id: string, request: Request): Promise<FormFailure | Response> {
  const [line] = readLines(await request.formData())
  const failure = checkLines([line], itemCheck())
  if (failure) return failure

  try {
    await post(`/${encodeURIComponent(id)}/items`, itemOf(line), request)
  } catch (error) {
    const { message, fields } = toFormFailure(error, t('orders.addUnknown'))
    const named = Object.entries(fields).map(([name, reason]) => [lineField(line.key, name), reason])
    return { message, fields: Object.fromEntries(named) }
  }
  return redirect(orderPath(id) + new URL(request.url).search)
}

/** Each line of the form has the ID of its product as key */
export async function receiveOrder(id: string, request: Request): Promise<FormFailure | Response> {
  const lines = readLines(await request.formData())
  const failure = checkLines(lines, checkLot)
  if (failure) return failure

  const items = lines.map(({ key, valueOf }) => ({
    productId: key,
    lotNumber: valueOf('lotNumber'),
    expiryDate: valueOf('expiryDate') || null,
  }))
  try {
    await post(`/${encodeURIComponent(id)}/receive`, { items }, request)
  } catch (error) {
    return expiryMismatch(error) ?? toLinesFailure(error, lines, t('orders.receiveUnknown'))
  }
  // Going back should not reopen the form of a received order
  return replace(orderPath(id) + new URL(request.url).search)
}

export async function settleReceipt(id: string, request: Request): Promise<SaveResult<string>> {
  const reconcile = (await request.formData()).get('intent') === 'reconcile'
  const path = `/${encodeURIComponent(id)}/receive/${reconcile ? 'reconcile' : 'retry'}`
  try {
    const order = await post(path, undefined, request)
    return { saved: order.status === 'RECEIVED' ? t('orders.receiptConfirmed') : t('orders.receiptReopened') }
  } catch (error) {
    return { failure: toFormFailure(error) }
  }
}

function post(path: string, body: object | undefined, request: Request, headers?: Record<string, string>) {
  return api<PurchaseOrder>(`/purchase-orders${path}`, {
    method: 'POST',
    headers,
    body: body && JSON.stringify(body),
    returnTo: request.url,
  })
}

const required = (field: FieldName) => t('form.required', { field: t(`fields.${field}`) })

const itemOf = ({ valueOf }: Line) => ({
  productId: valueOf('productId'),
  quantity: Number(valueOf('quantity')),
  unitCost: Number(valueOf('unitCost')),
})

function itemCheck() {
  const chosen = new Set<string>()
  return ({ valueOf }: Line) => {
    const productId = valueOf('productId')
    const repeated = chosen.has(productId)
    chosen.add(productId)
    return {
      productId: !productId ? required('productId') : repeated ? t('orders.productRepeated') : undefined,
      quantity: checkQuantity(valueOf('quantity')),
      unitCost: valueOf('unitCost') ? checkAmount(valueOf('unitCost')) : required('unitCost'),
    }
  }
}

function checkQuantity(value: string) {
  if (!value) return required('quantity')
  if (!/^\d+$/.test(value) || Number(value) === 0) return t('orders.quantityWhole')
  if (Number(value) > MAX_QUANTITY) return t('orders.quantityTooLarge', { max: MAX_QUANTITY })
}

function checkLot({ valueOf }: Line) {
  const lotNumber = valueOf('lotNumber')
  const expiryDate = valueOf('expiryDate')
  const tooLong = lotNumber.length > MAX_LOT_NUMBER
  return {
    lotNumber: !lotNumber
      ? required('lotNumber')
      : tooLong
        ? t('form.tooLong', { field: t('fields.lotNumber'), max: MAX_LOT_NUMBER })
        : undefined,
    expiryDate: expiryDate && expiryDate < localDay() ? t('orders.expiryPast') : undefined,
  }
}

function expiryMismatch(error: unknown) {
  if (!(error instanceof ApiError) || error.code !== 'LOT_EXPIRY_MISMATCH') return undefined
  const { productId, existingExpiryDate } = (error.data ?? {}) as { productId?: string; existingExpiryDate?: string | null }
  if (!productId || existingExpiryDate === undefined) return undefined
  const reason = existingExpiryDate
    ? t('orders.lotExpires', { date: formatDate(existingExpiryDate) })
    : t('orders.lotWithoutExpiry')
  return fieldFailure({ [lineField(productId, 'expiryDate')]: reason })
}
