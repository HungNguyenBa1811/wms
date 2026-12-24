import { createBrowserRouter, redirect, type ActionFunctionArgs, type LoaderFunctionArgs } from 'react-router'
import { AppLayout } from '~/components/AppLayout'
import { api, getToken, setToken } from '~/lib/api'
import { ErrorPage } from '~/pages/ErrorPage'
import { InventoryLotsPage } from '~/pages/InventoryLotsPage'
import { LoginPage } from '~/pages/LoginPage'
import { PurchaseOrdersPage } from '~/pages/PurchaseOrdersPage'

const list = (path: string) => ({ request }: LoaderFunctionArgs) => api(path + new URL(request.url).search)

async function login({ request }: ActionFunctionArgs) {
  const form = await request.formData()
  try {
    const { accessToken } = await api<{ accessToken: string }>('/auth/login', {
      method: 'POST',
      body: JSON.stringify(Object.fromEntries(form)),
    })
    setToken(accessToken)
  } catch (error) {
    return (error as Error).message
  }
  return redirect('/')
}

// Scaffold: these pages only prove the wiring, the real UI replaces them
export const router = createBrowserRouter([
  { path: '/login', Component: LoginPage, action: login },
  {
    path: '/',
    Component: AppLayout,
    ErrorBoundary: ErrorPage,
    HydrateFallback: () => null,
    loader: () => (getToken() ? null : redirect('/login')),
    children: [
      { index: true, loader: () => redirect('/purchase-orders') },
      {
        ErrorBoundary: ErrorPage,
        children: [
          { path: 'purchase-orders', Component: PurchaseOrdersPage, loader: list('/purchase-orders') },
          { path: 'inventory-lots', Component: InventoryLotsPage, loader: list('/inventory-lots') },
        ],
      },
    ],
  },
])
