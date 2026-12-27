import { accountLinks, accountRoute } from '~/modules/auth'
import { catalogLinks, catalogRoute } from '~/modules/catalog'
import { dashboardRoute } from '~/modules/dashboard'
import { inventoryLotsRoute, lotLinks } from '~/modules/inventory'
import { orderLinks, purchaseOrdersRoute } from '~/modules/purchase-orders'
import { reportLinks, reportsRoute } from '~/modules/reports'
import { t } from '~/shared/i18n'

interface PageLink {
  to: string
  label: string
}

interface Section extends PageLink {
  icon: string
  children?: PageLink[]
}

export const getSections = (): Section[] => [
  {
    to: dashboardRoute.path,
    label: t('nav.dashboard'),
    icon: 'M3 11 12 3l9 8v9a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1v-9Z',
  },
  {
    to: purchaseOrdersRoute.path,
    label: t('nav.orders'),
    icon: 'M12 2v11m-4-4 4 4 4-4M7 5H5L2 15v5a1 1 0 0 0 1 1h18a1 1 0 0 0 1-1v-5L19 5h-2M2 15h6l1.5 2h5l1.5-2h6',
    children: orderLinks(),
  },
  {
    to: inventoryLotsRoute.path,
    label: t('nav.lots'),
    icon: 'm12 2 9 5v10l-9 5-9-5V7l9-5Zm0 20V12M3 7l9 5 9-5M7.5 4.5l9 5V13',
    children: lotLinks(),
  },
  {
    to: catalogRoute.path,
    label: t('nav.catalog'),
    icon: 'M4 4h7v7H4V4Zm9 0h7v7h-7V4ZM4 13h7v7H4v-7Zm9 0h7v7h-7v-7Z',
    children: catalogLinks(),
  },
  {
    to: reportsRoute.path,
    label: t('nav.reports'),
    icon: 'M3 3v17a1 1 0 0 0 1 1h17M8 17v-5m5 5V7m5 10v-7',
    children: reportLinks(),
  },
  {
    to: accountRoute.path,
    label: t('nav.account'),
    icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm-8 9a8 8 0 0 1 16 0',
    children: accountLinks(),
  },
]

/** A link with a query wins over the plain link to the same page */
export function findCurrent(links: PageLink[], { pathname, search }: { pathname: string; search: string }) {
  const params = new URLSearchParams(search)
  const matches = links.filter(({ to }) => {
    const [path, query] = to.split('?')
    const onPage = pathname === path || pathname.startsWith(`${path}/`)
    return onPage && [...new URLSearchParams(query)].every(([name, value]) => params.get(name) === value)
  })
  return matches.find(({ to }) => to.includes('?')) ?? matches[0]
}
