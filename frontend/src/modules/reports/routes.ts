import { redirect, type RouteObject } from 'react-router'
import { requirePermission } from '~/modules/auth'
import { movementsPath, stockMovementRoute } from '~/modules/inventory'
import { t } from '~/shared/i18n'
import {
  generateDailyInbound,
  loadBalances,
  loadDailyInbound,
  loadExpiry,
  loadInbound,
  loadMovements,
  loadMovementsCsv,
  loadStock,
  loadSuppliers,
} from './requests'

export const dailyInboundRoute = {
  path: '/reports/daily-inbound',
  lazy: { Component: async () => (await import('./DailyInboundPage')).DailyInboundPage },
  loader: ({ request }) => loadDailyInbound(request),
  action(args) {
    requirePermission(args, 'manage')
    return generateDailyInbound('/reports/daily-inbound', args.request)
  },
} satisfies RouteObject

export const inboundRoute = {
  path: '/reports/inbound',
  lazy: { Component: async () => (await import('./InboundPage')).InboundPage },
  loader: ({ request }) => loadInbound(request),
} satisfies RouteObject

export const expiryRoute = {
  path: '/reports/expiry',
  lazy: { Component: async () => (await import('./ExpiryPage')).ExpiryPage },
  loader: ({ request }) => loadExpiry(request),
} satisfies RouteObject

export const stockRoute = {
  path: '/reports/stock',
  lazy: { Component: async () => (await import('./StockPage')).StockPage },
  loader: ({ request }) => loadStock(request),
} satisfies RouteObject

export const balancesRoute = {
  path: '/reports/balances',
  lazy: { Component: async () => (await import('./BalancesPage')).BalancesPage },
  loader: ({ request }) => loadBalances(request),
} satisfies RouteObject

export const suppliersRoute = {
  path: '/reports/suppliers',
  lazy: { Component: async () => (await import('./SuppliersPage')).SuppliersPage },
  loader: ({ request }) => loadSuppliers(request),
} satisfies RouteObject

export const movementsRoute = {
  path: movementsPath,
  lazy: { Component: async () => (await import('./MovementsPage')).MovementsPage },
  loader: ({ request }) => loadMovements(request),
} satisfies RouteObject

export const movementsCsvRoute = {
  path: '/reports/movements/export',
  loader: ({ request }) => loadMovementsCsv(request),
  shouldRevalidate: () => false,
} satisfies RouteObject

export const reportsRoute = {
  path: '/reports',
  children: [
    { index: true, loader: () => redirect(dailyInboundRoute.path) },
    dailyInboundRoute,
    inboundRoute,
    expiryRoute,
    stockRoute,
    balancesRoute,
    suppliersRoute,
    movementsRoute,
    movementsCsvRoute,
    stockMovementRoute,
  ],
} satisfies RouteObject

export const reportLinks = () => [
  { to: dailyInboundRoute.path, label: t('reports.dailyInbound') },
  { to: inboundRoute.path, label: t('reports.inbound') },
  { to: expiryRoute.path, label: t('reports.expiry') },
  { to: stockRoute.path, label: t('reports.stock') },
  { to: balancesRoute.path, label: t('reports.balances') },
  { to: suppliersRoute.path, label: t('nav.suppliers') },
  { to: movementsRoute.path, label: t('reports.movements') },
]
