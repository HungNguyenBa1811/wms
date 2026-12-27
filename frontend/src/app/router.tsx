import { createBrowserRouter, data, redirect } from 'react-router'
import { accountRoute, loginRoute, requireAuth } from '~/modules/auth'
import { catalogRoute } from '~/modules/catalog'
import { dashboardRoute } from '~/modules/dashboard'
import { inventoryLotRoute, inventoryLotsRoute } from '~/modules/inventory'
import { purchaseOrderRoute, purchaseOrdersRoute } from '~/modules/purchase-orders'
import { reportsRoute } from '~/modules/reports'
import { settingsRoute } from '~/modules/settings'
import { AppLayout } from './AppLayout'
import { ErrorPage } from './ErrorPage'

export const router = createBrowserRouter([
  { ...loginRoute, ErrorBoundary: ErrorPage },
  {
    path: '/',
    Component: AppLayout,
    ErrorBoundary: ErrorPage,
    HydrateFallback: () => null,
    loader: requireAuth,
    shouldRevalidate: () => true,
    children: [
      { index: true, loader: () => redirect(dashboardRoute.path) },
      {
        ErrorBoundary: ErrorPage,
        children: [
          dashboardRoute,
          purchaseOrdersRoute,
          purchaseOrderRoute,
          inventoryLotsRoute,
          inventoryLotRoute,
          catalogRoute,
          reportsRoute,
          accountRoute,
          settingsRoute,
          {
            path: '*',
            loader() {
              throw data(null, { status: 404 })
            },
          },
        ],
      },
    ],
  },
])
