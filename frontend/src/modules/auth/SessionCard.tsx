import { formatDateTime } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { CanDoLists, Detail, DetailList } from '~/shared/lists'
import { Card, CardContent, CardHeader, CardTitle } from '~/shared/ui'
import type { Session } from './types'

export function SessionCard({ session }: { session: Session }) {
  const { t } = useTranslation()
  const admin = session.role === 'ADMIN'
  const everyone = t('auth.everyone', { returnObjects: true })
  const adminOnly = t('auth.adminOnly', { returnObjects: true })
  return (
    <Card className="max-w-2xl [&_dl]:mt-0">
      <CardHeader>
        <CardTitle><h2 className="m-0 text-lg font-semibold">{t('auth.session')}</h2></CardTitle>
      </CardHeader>
      <CardContent>
        <DetailList>
          <Detail label={t('fields.username')}>{session.username}</Detail>
          <Detail label={t('auth.role')}>{admin ? t('common.admin') : t('common.staff')}</Detail>
          <Detail label={t('auth.signedInUntil')}>{formatDateTime(session.expiresAt)}</Detail>
        </DetailList>
        <CanDoLists
          can={admin ? [...everyone, ...adminOnly] : everyone}
          cannot={t('auth.nobody', { returnObjects: true })}
        />
      </CardContent>
    </Card>
  )
}
