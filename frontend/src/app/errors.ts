import { t } from '~/shared/i18n'

interface ErrorKind {
  /** Names the texts of this error */
  key: 'offline' | 'badAddress' | 'forbidden' | 'notFound' | 'conflict' | 'tooMany' | 'unavailable' | 'client' | 'server' | 'page'
  icon: string
  /** The same request may work later */
  retry?: boolean
}

const unavailable: ErrorKind = { key: 'unavailable', icon: 'fas fa-plug', retry: true }

const kinds: Record<number, ErrorKind> = {
  // The API client uses 0 when no answer arrived
  0: { key: 'offline', icon: 'fas fa-wifi', retry: true },
  400: { key: 'badAddress', icon: 'fas fa-filter' },
  403: { key: 'forbidden', icon: 'fas fa-lock' },
  404: { key: 'notFound', icon: 'fas fa-search' },
  409: { key: 'conflict', icon: 'fas fa-random', retry: true },
  429: { key: 'tooMany', icon: 'fas fa-hourglass-half', retry: true },
  502: unavailable,
  503: unavailable,
  504: unavailable,
}

const clientError: ErrorKind = { key: 'client', icon: 'fas fa-exclamation-triangle' }
const serverError: ErrorKind = { key: 'server', icon: 'fas fa-server', retry: true }
const pageError: ErrorKind = { key: 'page', icon: 'fas fa-bug', retry: true }

/** No status means that the page itself failed, not a request */
export function describeError(status?: number) {
  const { key, icon, retry } = kindOf(status)
  return { icon, retry, title: t(`errors.${key}.title`), help: t(`errors.${key}.help`) }
}

function kindOf(status?: number) {
  if (status === undefined) return pageError
  return kinds[status] ?? (status >= 500 ? serverError : clientError)
}
