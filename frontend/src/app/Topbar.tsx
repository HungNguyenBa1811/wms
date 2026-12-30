import { Link } from 'react-router'
import { dashboardRoute } from '~/modules/dashboard'
import { useTranslation } from '~/shared/i18n'
import { Logo } from '~/shared/ui'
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
        <Logo />
        WMS
      </Link>
      <div className="ml-auto shrink-0"><ThemeToggle /></div>
      <AccountMenu username={username} onSignOut={onSignOut} />
    </header>
  )
}
