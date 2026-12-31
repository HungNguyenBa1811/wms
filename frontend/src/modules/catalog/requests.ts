import { redirect } from 'react-router'
import { can } from '~/modules/auth'
import { api, ApiError, loadPage, type Page } from '~/shared/api'
import { fieldFailure, requestKeyHeader, toFormFailure, type FormFailure, type OptionPage } from '~/shared/forms'
import { t } from '~/shared/i18n'
import { withoutBack } from '~/shared/navigation'
import { catalogPath, checkField } from './resources'
import type { CatalogField, CatalogRecord, ListData, Names, RecordData, Resource } from './types'

const OPTIONS_PER_PAGE = 20

export async function loadList(resource: Resource, request: Request): Promise<ListData> {
  const page = await loadPage<CatalogRecord>(resource.path, request)
  const filters = Object.fromEntries(new URL(request.url).searchParams)
  const names = {
    ...(await loadNames(resource.fields, page.content, request)),
    ...(await loadNames(resource.filters, [filters], request)),
  }
  return { resource, page, names, canEdit: can(resource.kind === 'supplier' ? 'purchase' : 'manage') }
}

export async function loadRecord(resource: Resource, id: string, request: Request): Promise<RecordData> {
  const record = await getRecord(resource, id, request)
  const names = await loadNames(resource.fields, [record], request)
  return { resource, record, names, canEdit: can(resource.kind === 'supplier' ? 'purchase' : 'manage') }
}

export async function loadOptions(resource: Resource, request: Request): Promise<OptionPage> {
  const { searchParams } = new URL(request.url)
  const query = new URLSearchParams({
    search: searchParams.get('search') ?? '',
    page: searchParams.get('page') ?? '0',
    size: String(OPTIONS_PER_PAGE),
  })
  query.append('sort', 'name,asc')
  query.append('sort', 'id,asc')

  try {
    const result = await api<Page<CatalogRecord>>(`${resource.path}?${query}`, {
      signal: request.signal,
      returnTo: location.href,
    })
    return {
      options: result.content.map((record) => ({ id: record.id, label: resource.labelOf(record) })),
      page: result.page,
      hasMore: result.page + 1 < result.totalPages,
    }
  } catch (error) {
    if (!(error instanceof ApiError)) throw error
    return { options: [], page: 0, hasMore: false, error: error.message }
  }
}

export async function saveRecord(resource: Resource, request: Request, id?: string): Promise<FormFailure | Response> {
  const form = await request.formData()
  const noun = { record: t(`catalog.${resource.kind}.one`) }
  const valueOf = (field: CatalogField) => String(form.get(field.name) ?? '').trim()
  const failure = fieldFailure(
    Object.fromEntries(
      resource.fields.map((field) => {
        const cleared = field.permanent && !valueOf(field) && form.get(`saved.${field.name}`)
        return [
          field.name,
          cleared
            ? t('catalog.permanent', { field: t(`fields.${field.name}`).toLowerCase() })
            : checkField(field, valueOf(field)),
        ]
      }),
    ),
  )
  if (failure) return failure

  // On update the server ignores missing fields, so a cleared one is sent as an empty string
  const sent = resource.fields.filter((field) => valueOf(field) || (id && !field.permanent))
  const body = Object.fromEntries(
    sent.map((field) => [field.name, field.numeric ? Number(valueOf(field)) : valueOf(field)]),
  )

  try {
    const saved = await api<CatalogRecord>(id ? recordPath(resource, id) : resource.path, {
      method: id ? 'PUT' : 'POST',
      headers: requestKeyHeader(form),
      body: JSON.stringify(body),
      returnTo: request.url,
    })
    return redirect(catalogPath(resource, saved.id) + new URL(request.url).search)
  } catch (error) {
    const result = toFormFailure(error, t('catalog.saveUnknown', noun))
    if (error instanceof ApiError && error.status === 409 && error.code !== 'REQUEST_KEY_REUSED')
      result.message = t('catalog.duplicate', { message: result.message })
    return result
  }
}

export async function deleteRecord(resource: Resource, request: Request, id: string): Promise<FormFailure | Response> {
  try {
    await api<void>(recordPath(resource, id), { method: 'DELETE', returnTo: request.url })
  } catch (error) {
    return toFormFailure(error, t('catalog.deleteUnknown', { record: t(`catalog.${resource.kind}.one`) }))
  }
  return redirect(catalogPath(resource) + withoutBack(new URL(request.url).search))
}

const recordPath = (resource: Resource, id: string) => `${resource.path}/${encodeURIComponent(id)}`

function getRecord(resource: Resource, id: string, request: Request) {
  return api<CatalogRecord>(recordPath(resource, id), { signal: request.signal, returnTo: request.url })
}

// One request per distinct ID, because the API has no lookup for several IDs
export async function lookupLabels(resource: Resource, ids: string[], request: Request): Promise<Names> {
  const lookups = [...new Set(ids)].map(async (id) => {
    try {
      return [id, resource.labelOf(await getRecord(resource, id, request))]
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      return [id, id]
    }
  })
  return Object.fromEntries(await Promise.all(lookups))
}

export async function loadNames(
  fields: { name: string; reference?: Resource }[],
  records: object[],
  request: Request,
): Promise<Names> {
  const lookups = fields.map(({ name, reference }) => {
    const ids = records.map((record) => (record as CatalogRecord)[name]).filter(Boolean).map(String)
    return reference ? lookupLabels(reference, ids, request) : {}
  })
  return Object.assign({}, ...(await Promise.all(lookups)))
}
