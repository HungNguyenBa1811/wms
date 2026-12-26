import { createBrowserRouter, redirect } from 'react-router'
import { accountRoute, loginRoute, requireAuth } from '~/modules/auth'
import { catalogRoute } from '~/modules/catalog'
import { inventoryLotsRoute } from '~/modules/inventory'
import { purchaseOrdersRoute } from '~/modules/purchase-orders'
import { AppLayout } from './AppLayout'
import { ErrorPage } from './ErrorPage'

export const router = createBrowserRouter([
  loginRoute,
  {
    path: '/',
    Component: AppLayout,
    ErrorBoundary: ErrorPage,
    HydrateFallback: () => null,
    loader: requireAuth,
    shouldRevalidate: () => true,
    children: [
      { index: true, loader: () => redirect(purchaseOrdersRoute.path) },
      {
        ErrorBoundary: ErrorPage,
        children: [purchaseOrdersRoute, inventoryLotsRoute, catalogRoute, accountRoute],
      },
    ],
  },
])
