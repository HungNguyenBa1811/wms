import { isRouteErrorResponse, useNavigate, useRouteError } from 'react-router'
import { dashboardRoute } from '~/modules/dashboard'
import { ApiError } from '~/shared/api'
import { useTranslation } from '~/shared/i18n'
import { Button, LinkButton } from '~/shared/ui'
import { describeError } from './errors'

export function ErrorPage() {
  const { t } = useTranslation()
  const error = useRouteError()
  const navigate = useNavigate()
  const status = isRouteErrorResponse(error) || error instanceof ApiError ? error.status : undefined
  const { icon, title, help, retry } = describeError(status)
  const answer = error instanceof ApiError ? [error.message, ...error.detail] : []
  // React Router numbers its history entries, and the first one has nothing to go back to
  const canGoBack = window.history.state?.idx > 0

  return (
    <div role="alert" className="grid min-h-[70dvh] place-content-center justify-items-center gap-3 p-6 text-center">
      <i className={`${icon} text-4xl text-muted-foreground`} aria-hidden />
      {!!status && <p className="m-0 text-sm font-medium text-muted-foreground">{t('errors.status', { status })}</p>}
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{title}</h1>
      <p className="m-0 max-w-md text-muted-foreground">{help}</p>
      {answer.length > 0 && (
        <div className="max-w-md rounded-lg border bg-muted px-4 py-3 text-sm wrap-anywhere">
          {answer.map((line) => <p key={line} className="m-0">{line}</p>)}
        </div>
      )}
      <div className="mt-3 flex flex-wrap justify-center gap-3">
        {retry && (
          <Button className="h-10 px-4" onClick={() => window.location.reload()}>
            <i className="fas fa-redo" aria-hidden />
            {t('errors.tryAgain')}
          </Button>
        )}
        {canGoBack && (
          <Button variant="outline" className="h-10 px-4" onClick={() => navigate(-1)}>{t('errors.goBack')}</Button>
        )}
        <LinkButton variant="outline" className="h-10 px-4" to={dashboardRoute.path}>
          {t('errors.goToDashboard')}
        </LinkButton>
      </div>
    </div>
  )
}
