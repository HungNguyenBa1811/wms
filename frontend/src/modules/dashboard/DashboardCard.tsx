import type { ReactNode } from 'react'
import { useTranslation } from '~/shared/i18n'
import { TextLink } from '~/shared/navigation'
import { Card, CardAction, CardContent, CardHeader, CardTitle } from '~/shared/ui'

export interface DashboardCardProps {
  title: string
  viewAll?: string
  error?: string
  className?: string
  children: ReactNode
}

export function DashboardCard({ title, viewAll, error, className, children }: DashboardCardProps) {
  const { t } = useTranslation()
  return (
    <Card className={className}>
      <CardHeader>
        <CardTitle><h2 className="m-0 text-base font-semibold">{title}</h2></CardTitle>
        {viewAll && (
          <CardAction>
            <TextLink to={viewAll} aria-label={t('dashboard.viewAllOf', { title })}>{t('dashboard.viewAll')}</TextLink>
          </CardAction>
        )}
      </CardHeader>
      <CardContent>
        {error ? (
          <p role="alert" className="m-0">
            <i className="fas fa-exclamation-triangle mr-2" aria-hidden />
            {error}
          </p>
        ) : (
          children
        )}
      </CardContent>
    </Card>
  )
}
