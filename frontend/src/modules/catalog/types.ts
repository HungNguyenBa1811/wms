import type { ComponentProps } from 'react'
import type { Page } from '~/shared/api'

export type CatalogRecord = { id: string; createdAt: string; createdBy: string | null } & Record<
  string,
  string | number | null
>

export interface CatalogField {
  name: string
  label: string
  hint?: string
  required?: boolean
  numeric?: boolean
  detailOnly?: boolean
  /** The API can replace this value but cannot clear it */
  permanent?: boolean
  /** The value is the ID of a record in this resource */
  reference?: Resource
  input?: ComponentProps<'input'>
  check?: (value: string) => string | undefined
}

export interface Resource {
  /** Path in the gateway API, and in the UI below /catalog */
  path: string
  title: string
  singular: string
  plural: string
  fields: CatalogField[]
  filters: CatalogField[]
  checkFilters?: (values: Record<string, string>) => Record<string, string | undefined>
  labelOf: (record: CatalogRecord) => string
}

export type Names = Record<string, string>

export interface ListData {
  resource: Resource
  page: Page<CatalogRecord>
  names: Names
  canEdit: boolean
}

export interface RecordData {
  resource: Resource
  record: CatalogRecord
  names: Names
  canEdit: boolean
}

export interface RecordFormData {
  resource: Resource
  record?: CatalogRecord
  names: Names
}
