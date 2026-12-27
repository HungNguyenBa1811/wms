import { Outlet, useLoaderData } from 'react-router'
import { useTranslation } from '~/shared/i18n'
import type { accountRoute } from './routes'

export function AccountLayout() {
  const { t } = useTranslation()
  const { username, role } = useLoaderData<typeof accountRoute.loader>()

  return (
    <div className="flex min-h-full flex-col has-data-fit:h-full">
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{t('nav.account')}</h1>
      <p className="mt-1 text-sm wrap-anywhere text-muted-foreground">
        {t('auth.signedInAs', { username, role: role === 'ADMIN' ? t('common.admin') : t('common.staff') })}
      </p>
      <div className="mt-6 min-h-0 flex-1 md:mt-8">
        <Outlet />
      </div>
    </div>
  )
}
