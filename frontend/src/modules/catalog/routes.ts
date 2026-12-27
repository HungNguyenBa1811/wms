import { redirect, type RouteObject } from 'react-router'
import { requireAdmin } from '~/modules/auth'
import { t } from '~/shared/i18n'
import { deleteRecord, loadList, loadOptions, loadRecord, saveRecord } from './requests'
import { catalogPath, products, resources } from './resources'
import type { RecordFormData, Resource } from './types'

export const catalogRoute = {
  path: '/catalog',
  children: [{ index: true, loader: () => redirect(catalogPath(products)) }, ...resources.flatMap(resourceRoutes)],
} satisfies RouteObject

export const catalogLinks = () =>
  resources.map((resource) => ({ to: catalogPath(resource), label: t(`catalog.${resource.kind}.title`) }))

function resourceRoutes(resource: Resource): RouteObject[] {
  const path = catalogPath(resource)
  const formPage = { Component: async () => (await import('./RecordFormPage')).RecordFormPage }
  return [
    {
      path,
      lazy: { Component: async () => (await import('./RecordListPage')).RecordListPage },
      loader: ({ request }) => loadList(resource, request),
    },
    { path: `${path}/options`, loader: ({ request }) => loadOptions(resource, request) },
    {
      path: `${path}/new`,
      lazy: formPage,
      loader(args): RecordFormData {
        requireAdmin(args)
        return { resource, names: {} }
      },
      action: ({ request }) => saveRecord(resource, request),
    },
    {
      path: `${path}/:id`,
      lazy: { Component: async () => (await import('./RecordPage')).RecordPage },
      loader: ({ request, params }) => loadRecord(resource, params.id!, request),
      action: ({ request, params }) => deleteRecord(resource, request, params.id!),
    },
    {
      path: `${path}/:id/edit`,
      lazy: formPage,
      async loader(args): Promise<RecordFormData> {
        requireAdmin(args)
        return loadRecord(resource, args.params.id!, args.request)
      },
      action: ({ request, params }) => saveRecord(resource, request, params.id),
    },
  ]
}
