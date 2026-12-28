import { useLocation } from 'react-router'
import { t } from '~/shared/i18n'

const PARAM = 'back'

const places = [
  ['/dashboard', 'places.dashboard'],
  ['/purchase-orders/', 'places.order'],
  ['/inventory-lots/', 'places.lot'],
  ['/reports/movements/', 'places.movement'],
  ['/reports/', 'places.report'],
] as const

/** Adds the current page to a link, so that the detail page it opens can lead back here */
export function useLinkFromHere() {
  const { pathname, search } = useLocation()
  return (path: string) => `${path}?${new URLSearchParams({ [PARAM]: pathname + search })}`
}

/** The page that opened this one, when it was not the list of the same records */
export function readBack(search: string) {
  const to = new URLSearchParams(search).get(PARAM)
  // Anyone can edit the address, so only a path inside the app is accepted
  if (!to || !/^\/[^/\\]/.test(to)) return undefined
  return { to, label: t(places.find(([path]) => to.startsWith(path))?.[1] ?? 'places.previous') }
}

export function withoutBack(search: string) {
  const params = new URLSearchParams(search)
  params.delete(PARAM)
  return params.size > 0 ? `?${params}` : ''
}
