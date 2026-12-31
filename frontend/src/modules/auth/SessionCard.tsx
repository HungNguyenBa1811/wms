import { formatDateTime } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { CanDoLists, Detail, DetailList } from '~/shared/lists'
import { Card, CardContent, CardHeader, CardTitle } from '~/shared/ui'
import { can } from './session'
import type { Session } from './types'

export function SessionCard({ session }: { session: Session }) {
  const { t } = useTranslation()
  const everyone = t('auth.everyone', { returnObjects: true })
  const allowed: string[] = [...everyone]
  if (can('purchase', session)) allowed.push(t('auth.purchase'))
  if (can('receive', session)) allowed.push(t('auth.receive'))
  if (can('manage', session)) allowed.push(...t('auth.management', { returnObjects: true }))
  if (can('accounts', session)) allowed.push(t('auth.accounts'))
  return (
    <Card className="max-w-2xl [&_dl]:mt-0">
      <CardHeader>
        <CardTitle><h2 className="m-0 text-lg font-semibold">{t('auth.session')}</h2></CardTitle>
      </CardHeader>
      <CardContent>
        <DetailList>
          <Detail label={t('fields.username')}>{session.username}</Detail>
          <Detail label={t('auth.role')}>{t(`auth.roles.${session.role}`)}</Detail>
          <Detail label={t('auth.signedInUntil')}>{formatDateTime(session.expiresAt)}</Detail>
        </DetailList>
        <CanDoLists
          can={allowed}
          cannot={t('auth.nobody', { returnObjects: true })}
        />
      </CardContent>
    </Card>
  )
}
