import { formatDateTime } from '~/shared/format'
import { Detail, DetailList } from '~/shared/lists'
import { Card, CardContent, CardHeader, CardTitle } from '~/shared/ui'
import type { Session } from './types'

const everyone = ['View orders, lots, catalog and reports', 'Export stock movements', 'Change your own password']
const adminOnly = [
  'Create, edit and delete catalog records',
  'Generate daily inbound reports',
  'Create and lock staff accounts, and reset their passwords',
]
const nobody = ['Change a username or email', 'Hack into NASA system', 'Pat Mari']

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
        <div className="@container">
          <div className="grid gap-6 @md:grid-cols-2">
            <IconList title="What you can do here" icon="fas fa-check" items={admin ? [...everyone, ...adminOnly] : everyone} />
            <IconList title="What you can't do here" icon="fas fa-times" items={nobody} />
          </div>
        </div>
      </CardContent>
    </Card>
  )
}

function IconList({ title, icon, items }: { title: string; icon: string; items: string[] }) {
  return (
    <section>
      <h3 className="mt-0 mb-3 text-sm font-semibold">{title}</h3>
      <ul className="m-0 grid list-none gap-2 p-0 text-sm">
        {items.map((item) => (
          <li key={item} className="flex gap-2.5">
            <i className={`${icon} mt-1 w-3.5 shrink-0 text-center text-xs text-muted-foreground`} aria-hidden />
            {item}
          </li>
        ))}
      </ul>
    </section>
  )
}
