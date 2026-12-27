import { Link } from 'react-router'
import { dashboardRoute } from '~/modules/dashboard'
import { useTranslation } from '~/shared/i18n'
import { AccountMenu } from './AccountMenu'
import { ThemeToggle } from './ThemeToggle'
import { TopbarButton } from './TopbarButton'

interface TopbarProps {
  username: string
  sidebarId: string
  sidebarOpen: boolean
  onToggle: () => void
  onSignOut: () => void
}

const linkStyle = 'flex items-center gap-2.5 rounded-lg p-1 focus-visible:outline-2 focus-visible:outline-sidebar-ring'

export function Topbar({ username, sidebarId, sidebarOpen, onToggle, onSignOut }: TopbarProps) {
  const { t } = useTranslation()
  return (
    <header className="flex h-16 shrink-0 items-center gap-2 pr-4 max-sm:gap-0.5 max-sm:pr-2 text-sidebar-foreground md:pr-8">
      <div className="flex w-18 shrink-0 justify-center">
        <TopbarButton
          label={sidebarOpen ? t('app.closeMenu') : t('app.openMenu')}
          aria-expanded={sidebarOpen}
          aria-controls={sidebarId}
          onClick={onToggle}
        >
          <i className="fas fa-bars" aria-hidden />
        </TopbarButton>
      </div>
      <Link to={dashboardRoute.path} className={`${linkStyle} font-bold tracking-wide text-sidebar-primary`}>
        <svg aria-hidden="true" className="w-7" viewBox="0 0 36 32" fill="currentColor">
          <path d="M1 7 8 3l10 5.5L28 3l7 4-17 9L1 7Zm0 3 7 3.7v6.4l6.2 3.4v-6.6l3.8 2v12L1 22zm34 0-7 3.7v6.4l-6.2 3.4v-6.6L18 19v12l17-9z" />
        </svg>
        WMS
      </Link>
      <div className="ml-auto shrink-0"><ThemeToggle /></div>
      <AccountMenu username={username} onSignOut={onSignOut} />
    </header>
  )
}
