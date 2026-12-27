import type { CatalogField, CatalogRecord, Filter, Resource } from './types'

const MAX_LENGTH = 255

const name: CatalogField = { name: 'name', label: 'Name', required: true }
const description: CatalogField = { name: 'description', label: 'Description' }
const priceInput = { inputMode: 'decimal' } as const

function checkPrice(value: string) {
  if (!/^\d+(\.\d+)?$/.test(value)) return 'Enter a number such as 15.50'
  if (!/^\d{1,13}(\.\d{1,2})?$/.test(value)) return 'Use at most 13 digits and 2 decimals'
  if (Number(value) === 0) return 'Price must be greater than 0'
}

const searchBy = (label: string): Filter => ({ type: 'search', name: 'search', label })

export const categories: Resource = {
  path: '/categories',
  title: 'Categories',
  singular: 'category',
  plural: 'categories',
  fields: [name, description],
  filters: [searchBy('name or description')],
  notes: {
    can: [
      'Group products, then filter the product list by category',
      'Change the name and description later',
      'Delete a category once it has no products',
    ],
    cannot: ['Reuse a name, even from a deleted category'],
  },
  labelOf: (record) => String(record.name),
}

export const products: Resource = {
  path: '/products',
  title: 'Products',
  singular: 'product',
  plural: 'products',
  code: 'productCode',
  fields: [
    { name: 'productCode', label: 'Product code', required: true },
    name,
    { name: 'categoryId', label: 'Category', required: true, reference: categories },
    { name: 'price', label: 'Price', required: true, numeric: true, input: priceInput, check: checkPrice },
    { ...description, detailOnly: true },
  ],
  filters: [searchBy('code or name'), { type: 'record', name: 'categoryId', label: 'Category', reference: categories }],
  notes: {
    can: [
      'Find it later by the start of its code or part of its name',
      'Change every field later, including the code',
      'Delete a product once it has no stock and no open order',
    ],
    cannot: ['Reuse a product code, even from a deleted product', 'Set stock directly, because it only comes in by receiving an order'],
  },
  labelOf: (record) => `${record.name} (${record.productCode})`,
}

export const warehouses: Resource = {
  path: '/warehouses',
  title: 'Warehouses',
  singular: 'warehouse',
  plural: 'warehouses',
  code: 'warehouseCode',
  fields: [
    { name: 'warehouseCode', label: 'Warehouse code', required: true },
    name,
    { name: 'location', label: 'Location', required: true },
  ],
  filters: [searchBy('code, name or location')],
  notes: {
    can: [
      'Find it later by the start of its code, or part of its name or location',
      'Change every field later, including the code',
      'Delete a warehouse once it has no stock and no open order',
    ],
    cannot: ['Reuse a warehouse code, even from a deleted warehouse', 'Move stock from one warehouse to another'],
  },
  labelOf: (record) => `${record.name} (${record.warehouseCode})`,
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
      hint: 'Use 8-15 digits, optionally starting with +',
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
  filters: [searchBy('name, phone or email')],
  notes: {
    can: [
      'Save only a name now and add the contact details later',
      'Find it later by part of its name, phone or email',
      'Delete a supplier once it has no open order',
    ],
    cannot: ['Remove a saved phone number, only replace it'],
  },
  labelOf: (record) => String(record.name),
}

export const productFilter: Filter = { type: 'record', name: 'productId', label: 'Product', reference: products }
export const warehouseFilter: Filter = { type: 'record', name: 'warehouseId', label: 'Warehouse', reference: warehouses }
export const supplierFilter: Filter = { type: 'record', name: 'supplierId', label: 'Supplier', reference: suppliers }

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
