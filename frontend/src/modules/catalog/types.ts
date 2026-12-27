import type { ComponentProps } from 'react'
import type { Page } from '~/shared/api'
import type { Choice } from '~/shared/filters'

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

export type Filter =
  | { type: 'search'; name: string; label: string }
  | { type: 'record'; name: string; label: string; reference: Resource }
  | { type: 'choice'; name: string; label: string; empty: string; choices: Choice[] }
  /** Sets from and to. Without `empty` the period is required. */
  | { type: 'period'; name: 'period'; label: string; empty?: string }

export interface Resource {
  /** Path in the gateway API, and in the UI below /catalog */
  path: string
  title: string
  singular: string
  plural: string
  fields: CatalogField[]
  /** Field shown below the name in a list */
  code?: string
  filters: Filter[]
  notes: { can: string[]; cannot: string[] }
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
