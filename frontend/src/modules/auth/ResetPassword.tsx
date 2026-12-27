import { useState } from 'react'
import { useFetcher } from 'react-router'
import { Field, FormError, type SaveResult } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
  Button,
} from '~/shared/ui'
import type { User } from './types'

export function ResetPassword({ user }: { user: User }) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const fetcher = useFetcher<SaveResult<string>>()
  const { saved, failure } = fetcher.data ?? {}
  const saving = fetcher.state !== 'idle'

  function changeOpen(next: boolean) {
    if (next) fetcher.reset()
    setOpen(next)
  }

  return (
    <AlertDialog open={open && !saved} onOpenChange={changeOpen}>
      <span role="status" className="self-center text-sm text-muted-foreground">{saved}</span>
      <AlertDialogTrigger
        render={
          <Button variant="outline" className="h-9" aria-label={t('staff.resetFor', { username: user.username })} />
        }
      >
        {t('staff.reset')}
      </AlertDialogTrigger>
      <AlertDialogContent>
        <fetcher.Form method="put" action={`/account/staff/${user.id}`} noValidate className="grid gap-5">
          <AlertDialogHeader>
            <AlertDialogTitle>{t('staff.reset')}</AlertDialogTitle>
            <AlertDialogDescription className="wrap-anywhere">
              {t('staff.resetHelp', { username: user.username })}
            </AlertDialogDescription>
          </AlertDialogHeader>
          <Field
            label={t('auth.newPassword')}
            name="newPassword"
            type="password"
            autoComplete="new-password"
            hint={t('auth.passwordHint')}
            error={failure?.fields.newPassword}
          />
          <Field
            label={t('auth.confirmNewPassword')}
            name="confirmNewPassword"
            type="password"
            autoComplete="new-password"
            error={failure?.fields.confirmNewPassword}
          />
          <FormError failure={failure} />
          <AlertDialogFooter>
            <AlertDialogCancel type="button" className="h-10 px-4">{t('common.cancel')}</AlertDialogCancel>
            <Button type="submit" className="h-10 px-4" disabled={saving}>
              {saving ? t('common.saving') : t('staff.reset')}
            </Button>
          </AlertDialogFooter>
        </fetcher.Form>
      </AlertDialogContent>
    </AlertDialog>
  )
}
