import type { ComponentProps } from 'react'
import type { Page } from '~/shared/api'
import type { Choice } from '~/shared/filters'
import type { FieldName, TextKey } from '~/shared/i18n'

export type CatalogRecord = { id: string; createdAt: string; createdBy: string | null } & Record<
  string,
  string | number | null
>

export interface CatalogField {
  /** Name in the API, which also names the label */
  name: FieldName
  hint?: TextKey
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
  | { type: 'search'; name: string; label: TextKey }
  | { type: 'record'; name: FieldName; reference: Resource }
  | { type: 'choice'; name: string; label: TextKey; empty: TextKey; choices: Choice[] }
  /** Sets from and to. Without `empty` the period is required. */
  | { type: 'period'; name: 'period'; label: TextKey; empty?: TextKey }

export type ResourceKind = 'category' | 'product' | 'warehouse' | 'supplier'

export interface Resource {
  /** Names its texts */
  kind: ResourceKind
  /** Path in the gateway API, and in the UI below /catalog */
  path: string
  fields: CatalogField[]
  /** Field shown below the name in a list */
  code?: string
  filters: Filter[]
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
