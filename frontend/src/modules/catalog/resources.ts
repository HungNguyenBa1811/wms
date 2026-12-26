import type { CatalogField, CatalogRecord, Resource } from './types'

const MAX_LENGTH = 255

const name: CatalogField = { name: 'name', label: 'Name', required: true }
const description: CatalogField = { name: 'description', label: 'Description' }
const priceInput = { inputMode: 'decimal' } as const

function checkPrice(value: string) {
  if (!/^\d+(\.\d+)?$/.test(value)) return 'Enter a number such as 15.50'
  if (!/^\d{1,13}(\.\d{1,2})?$/.test(value)) return 'Use at most 13 digits and 2 decimals'
}

function checkPositivePrice(value: string) {
  return checkPrice(value) ?? (Number(value) > 0 ? undefined : 'Price must be greater than 0')
}

export const categories: Resource = {
  path: '/categories',
  title: 'Categories',
  singular: 'category',
  plural: 'categories',
  fields: [name, description],
  filters: [{ ...name, required: false }, description],
  labelOf: (record) => String(record.name),
}

export const products: Resource = {
  path: '/products',
  title: 'Products',
  singular: 'product',
  plural: 'products',
  fields: [
    { name: 'productCode', label: 'Product code', required: true },
    name,
    { name: 'categoryId', label: 'Category', required: true, reference: categories },
    { name: 'price', label: 'Price', required: true, numeric: true, input: priceInput, check: checkPositivePrice },
    { ...description, detailOnly: true },
  ],
  filters: [
    { ...name, required: false },
    { name: 'productCode', label: 'Product code starts with' },
    { name: 'categoryId', label: 'Category', reference: categories },
    { name: 'priceFrom', label: 'Price from', input: priceInput, check: checkPrice },
    { name: 'priceTo', label: 'Price to', input: priceInput, check: checkPrice },
  ],
  checkFilters: ({ priceFrom, priceTo }) => ({
    priceTo: priceFrom && priceTo && Number(priceFrom) > Number(priceTo) ? 'Must not be below Price from' : undefined,
  }),
  labelOf: (record) => `${record.productCode} - ${record.name}`,
}

export const warehouses: Resource = {
  path: '/warehouses',
  title: 'Warehouses',
  singular: 'warehouse',
  plural: 'warehouses',
  fields: [
    { name: 'warehouseCode', label: 'Warehouse code', required: true },
    name,
    { name: 'location', label: 'Location', required: true },
  ],
  filters: [
    { name: 'warehouseCode', label: 'Warehouse code starts with' },
    { ...name, required: false },
    { name: 'location', label: 'Location' },
  ],
  labelOf: (record) => `${record.warehouseCode} - ${record.name}`,
}

export const suppliers: Resource = {
  path: '/suppliers',
  title: 'Suppliers',
  singular: 'supplier',
  plural: 'suppliers',
  fields: [
    name,
    {
      name: 'phone',
      label: 'Phone',
      hint: '8-15 digits, optionally starting with +',
      permanent: true,
      input: { type: 'tel' },
      check: (value) => (/^\+?[0-9]{8,15}$/.test(value) ? undefined : 'Use 8-15 digits, optionally starting with +'),
    },
    {
      name: 'email',
      label: 'Email',
      input: { type: 'email' },
      check: (value) => (/^[^\s@]+@[^\s@]+$/.test(value) ? undefined : 'Email is invalid'),
    },
    { name: 'address', label: 'Address' },
  ],
  filters: [
    { ...name, required: false },
    { name: 'phone', label: 'Phone' },
    { name: 'email', label: 'Email' },
    { name: 'address', label: 'Address' },
  ],
  labelOf: (record) => String(record.name),
}

export const resources = [products, categories, warehouses, suppliers]

export function catalogPath(resource: Resource, ...parts: string[]) {
  return ['/catalog' + resource.path, ...parts.map(encodeURIComponent)].join('/')
}

export function checkField(field: CatalogField, value: string) {
  if (!value) return field.required ? `${field.label} is required` : undefined
  if (value.length > MAX_LENGTH) return `${field.label} must be at most ${MAX_LENGTH} characters`
  return field.check?.(value)
}

export function displayValue(field: CatalogField, record: CatalogRecord, names: Record<string, string>) {
  const value = record[field.name]
  if (value === null || value === undefined || value === '') return '—'
  if (field.reference) return names[value] ?? String(value)
  if (field.numeric) return Number(value).toLocaleString('en-GB', { minimumFractionDigits: 2 })
  return String(value)
}
