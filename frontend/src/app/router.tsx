import { createBrowserRouter, redirect } from 'react-router'
import { loginRoute, requireAuth } from '~/modules/auth'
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
    children: [
      { index: true, loader: () => redirect(purchaseOrdersRoute.path) },
      {
        ErrorBoundary: ErrorPage,
        children: [purchaseOrdersRoute, inventoryLotsRoute],
      },
    ],
  },
])
