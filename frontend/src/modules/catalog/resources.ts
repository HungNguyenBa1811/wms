import { formatNumber } from '~/shared/format'
import { t } from '~/shared/i18n'
import type { CatalogField, CatalogRecord, Filter, Resource } from './types'

const MAX_LENGTH = 255

const name: CatalogField = { name: 'name', required: true }
const description: CatalogField = { name: 'description' }
const priceInput = { inputMode: 'decimal' } as const

function checkPrice(value: string) {
  if (!/^\d+(\.\d+)?$/.test(value)) return t('validation.priceFormat')
  if (!/^\d{1,13}(\.\d{1,2})?$/.test(value)) return t('validation.priceDigits')
  if (Number(value) === 0) return t('validation.pricePositive')
}

export const categories: Resource = {
  kind: 'category',
  path: '/categories',
  fields: [name, description],
  filters: [{ type: 'search', name: 'search', label: 'catalog.category.search' }],
  labelOf: (record) => String(record.name),
}

export const products: Resource = {
  kind: 'product',
  path: '/products',
  code: 'productCode',
  fields: [
    { name: 'productCode', required: true },
    name,
    { name: 'categoryId', required: true, reference: categories },
    { name: 'price', required: true, numeric: true, input: priceInput, check: checkPrice },
    { ...description, detailOnly: true },
  ],
  filters: [
    { type: 'search', name: 'search', label: 'catalog.product.search' },
    { type: 'record', name: 'categoryId', reference: categories },
  ],
  labelOf: (record) => `${record.name} (${record.productCode})`,
}

export const warehouses: Resource = {
  kind: 'warehouse',
  path: '/warehouses',
  code: 'warehouseCode',
  fields: [{ name: 'warehouseCode', required: true }, name, { name: 'location', required: true }],
  filters: [{ type: 'search', name: 'search', label: 'catalog.warehouse.search' }],
  labelOf: (record) => `${record.name} (${record.warehouseCode})`,
}

export const suppliers: Resource = {
  kind: 'supplier',
  path: '/suppliers',
  fields: [
    name,
    {
      name: 'phone',
      hint: 'validation.phone',
      permanent: true,
      input: { type: 'tel' },
      check: (value) => (/^\+?[0-9]{8,15}$/.test(value) ? undefined : t('validation.phone')),
    },
    {
      name: 'email',
      input: { type: 'email' },
      check: (value) => (/^[^\s@]+@[^\s@]+$/.test(value) ? undefined : t('form.invalidEmail')),
    },
    { name: 'address' },
  ],
  filters: [{ type: 'search', name: 'search', label: 'catalog.supplier.search' }],
  labelOf: (record) => String(record.name),
}

export const productFilter: Filter = { type: 'record', name: 'productId', reference: products }
export const warehouseFilter: Filter = { type: 'record', name: 'warehouseId', reference: warehouses }
export const supplierFilter: Filter = { type: 'record', name: 'supplierId', reference: suppliers }

export const resources = [products, categories, warehouses, suppliers]

export function catalogPath(resource: Resource, ...parts: string[]) {
  return ['/catalog' + resource.path, ...parts.map(encodeURIComponent)].join('/')
}

export function checkField(field: CatalogField, value: string) {
  const label = t(`fields.${field.name}`)
  if (!value) return field.required ? t('form.required', { field: label }) : undefined
  if (value.length > MAX_LENGTH) return t('form.tooLong', { field: label, max: MAX_LENGTH })
  return field.check?.(value)
}

export function displayValue(field: CatalogField, record: CatalogRecord, names: Record<string, string>) {
  const value = record[field.name]
  if (value === null || value === undefined || value === '') return '—'
  if (field.reference) return names[value] ?? String(value)
  if (field.numeric) return formatNumber(Number(value), { minimumFractionDigits: 2 })
  return String(value)
}
