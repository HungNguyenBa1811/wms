import { useState } from 'react'
import { useFetcher, useSearchParams } from 'react-router'
import type { Page } from '~/shared/api'
import { formatDateTime } from '~/shared/format'
import type { SaveResult } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Pager } from '~/shared/lists'
import { Button } from '~/shared/ui'
import { ResetPassword } from './ResetPassword'
import { RoleSelect } from './RoleSelect'
import type { User } from './types'

export function StaffList({ staff, error }: { staff?: Page<User>; error?: string }) {
  const { t } = useTranslation()
  const [params, setParams] = useSearchParams()
  return (
    <section className="flex min-h-0 min-w-0 flex-col">
      <h2 className="mt-0 mb-1 text-lg font-semibold">{t('staff.title')}</h2>
      <p className="mt-0 mb-4 text-sm text-muted-foreground">
        {t('staff.note')}
      </p>
      <div className="mb-3">
        <RoleSelect
          all
          aria-label={t('auth.role')}
          value={params.get('role') ?? ''}
          onChange={(event) => {
            const next = new URLSearchParams(params)
            next.delete('page')
            if (event.target.value) next.set('role', event.target.value)
            else next.delete('role')
            setParams(next)
          }}
        />
      </div>
      {error && (
        <p role="alert">
          <i className="fas fa-exclamation-triangle mr-2" aria-hidden />
          {error}
        </p>
      )}
      {staff && (
        <>
          {staff.content.length === 0 && <p className="text-muted-foreground">{t('staff.empty')}</p>}
          <ul
            key={staff.page}
            aria-label={t('staff.title')}
            className="m-0 min-h-0 flex-1 list-none divide-y overflow-y-auto border-t p-0 pr-3 [scrollbar-width:thin]"
          >
            {staff.content.map((user) => <StaffRow key={user.id + user.role} user={user} />)}
          </ul>
          <Pager data={staff} />
        </>
      )}
    </section>
  )
}

function StaffRow({ user }: { user: User }) {
  const { t } = useTranslation()
  const fetcher = useFetcher<SaveResult<string>>()
  const [role, setRole] = useState<string>(user.role)
  const busy = fetcher.state !== 'idle'

  function toggleLock() {
    fetcher.submit({ locked: String(!user.locked) }, { method: 'put', action: `/account/staff/${user.id}` })
  }

  return (
    <li className="flex flex-wrap items-center gap-x-6 gap-y-3 py-4">
      <div className="min-w-0 flex-[1_1_14rem] text-sm wrap-anywhere text-muted-foreground">
        <p className="m-0 text-base font-semibold text-foreground">{user.username}</p>
        <p className="m-0">{user.email}</p>
        <p className="mt-1 mb-0">
          <i className={`${user.locked ? 'fas fa-lock' : 'fas fa-check'} mr-2`} aria-hidden />
          {t(user.locked ? 'staff.locked' : 'staff.active', { time: formatDateTime(user.createdAt) })}
        </p>
      </div>
      <div className="grid gap-2">
        <fetcher.Form className="flex flex-wrap gap-2" method="put" action={`/account/staff/${user.id}`}>
          <RoleSelect
            aria-label={t('staff.roleFor', { username: user.username })}
            value={role}
            disabled={busy}
            onChange={(event) => setRole(event.target.value)}
          />
          {role !== user.role && (
            <Button type="submit" disabled={busy}>{t('staff.saveRole')}</Button>
          )}
        </fetcher.Form>
        <div className="flex flex-wrap gap-2">
          <Button
            type="button"
            variant="outline"
            className="h-9"
            aria-label={t(user.locked ? 'staff.unlockUser' : 'staff.lockUser', { username: user.username })}
            disabled={busy}
            onClick={toggleLock}
          >
            {user.locked ? t('staff.unlock') : t('staff.lock')}
          </Button>
          <ResetPassword user={user} />
        </div>
        {fetcher.data?.failure && (
          <p role="alert" className="mt-2 mb-0 text-sm text-destructive">{fetcher.data.failure.message}</p>
        )}
      </div>
    </li>
  )
}
