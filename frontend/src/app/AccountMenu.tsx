import { Link } from 'react-router'
import { changePasswordRoute } from '~/modules/auth'
import { settingsRoute } from '~/modules/settings'
import { useTranslation } from '~/shared/i18n'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLink,
  DropdownMenuTrigger,
} from '~/shared/ui'

export function AccountMenu({ username, onSignOut }: { username: string; onSignOut: () => void }) {
  const { t } = useTranslation()
  return (
    <DropdownMenu modal={false}>
      <DropdownMenuTrigger
        openOnHover
        closeDelay={150}
        className="flex min-h-11 min-w-0 cursor-pointer items-center gap-2.5 rounded-lg px-2 text-sm hover:text-sidebar-primary focus-visible:outline-2 focus-visible:outline-sidebar-ring data-popup-open:bg-sidebar-accent/60"
      >
        <span className="truncate">
          <span className="max-sm:sr-only">{t('app.hello')} </span>
          <strong className="font-semibold text-sidebar-primary">{username}</strong>
        </span>
        <i className="fas fa-user-circle text-2xl" aria-hidden />
      </DropdownMenuTrigger>
      <DropdownMenuContent>
        <DropdownMenuLink render={<Link to={changePasswordRoute.path} />}>
          <i className="fas fa-key fa-fw" aria-hidden />
          {t('auth.changePassword')}
        </DropdownMenuLink>
        <DropdownMenuLink render={<Link to={settingsRoute.path} />}>
          <i className="fas fa-cog fa-fw" aria-hidden />
          {t('settings.title')}
        </DropdownMenuLink>
        <DropdownMenuItem onClick={onSignOut}>
          <i className="fas fa-sign-out-alt fa-fw" aria-hidden />
          {t('app.signOut')}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
