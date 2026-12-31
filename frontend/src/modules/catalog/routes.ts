import { redirect, type RouteObject } from 'react-router'
import { requirePermission } from '~/modules/auth'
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
  const write = resource.kind === 'supplier' ? 'purchase' : 'manage'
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
        requirePermission(args, write)
        return { resource, names: {} }
      },
      action(args) {
        requirePermission(args, write)
        return saveRecord(resource, args.request)
      },
    },
    {
      path: `${path}/:id`,
      lazy: { Component: async () => (await import('./RecordPage')).RecordPage },
      loader: ({ request, params }) => loadRecord(resource, params.id!, request),
      action(args) {
        requirePermission(args, 'manage')
        return deleteRecord(resource, args.request, args.params.id!)
      },
    },
    {
      path: `${path}/:id/edit`,
      lazy: formPage,
      async loader(args): Promise<RecordFormData> {
        requirePermission(args, write)
        return loadRecord(resource, args.params.id!, args.request)
      },
      action(args) {
        requirePermission(args, write)
        return saveRecord(resource, args.request, args.params.id)
      },
    },
  ]
}
