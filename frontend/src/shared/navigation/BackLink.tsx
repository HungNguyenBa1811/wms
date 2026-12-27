import { Link, useLocation } from 'react-router'
import { useTranslation } from '~/shared/i18n'
import { readBack } from './back'

interface BackLinkProps {
  /** Path of the list that this record belongs to */
  list: string
  listName: string
}

/** Leads to the page that opened this one, or to the list with its filters */
export function BackLink({ list, listName }: BackLinkProps) {
  const { t } = useTranslation()
  const { search } = useLocation()
  const { to, label } = readBack(search) ?? { to: list + search, label: listName }

  return (
    <Link
      className="mb-4 inline-block text-sm text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring"
      to={to}
    >
      <i className="fas fa-arrow-left mr-2" aria-hidden />
      {t('nav.backTo', { place: label })}
    </Link>
  )
}
