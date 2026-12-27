import { formatDateTime } from '~/shared/format'
import { CanDoLists, Detail, DetailList } from '~/shared/lists'
import { Card, CardContent, CardHeader, CardTitle } from '~/shared/ui'
import type { Session } from './types'

const everyone = ['View orders, lots, catalog and reports', 'Export stock movements', 'Change your own password']
const adminOnly = [
  'Create, edit and delete catalog records',
  'Generate daily inbound reports',
  'Create and lock staff accounts, and reset their passwords',
]

export function SessionCard({ session }: { session: Session }) {
  const admin = session.role === 'ADMIN'
  return (
    <Card className="max-w-2xl [&_dl]:mt-0">
      <CardHeader>
        <CardTitle><h2 className="m-0 text-lg font-semibold">Your session</h2></CardTitle>
      </CardHeader>
      <CardContent>
        <DetailList>
          <Detail label="Username">{session.username}</Detail>
          <Detail label="Role">{admin ? 'Admin' : 'Staff'}</Detail>
          <Detail label="Signed in until">{formatDateTime(session.expiresAt)}</Detail>
        </DetailList>
        <CanDoLists can={admin ? [...everyone, ...adminOnly] : everyone} cannot={['Change a username or email']} />
      </CardContent>
    </Card>
  )
}
