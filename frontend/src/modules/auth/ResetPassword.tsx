import { useState } from 'react'
import { useFetcher } from 'react-router'
import { Field, FormError, type SaveResult } from '~/shared/forms'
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
        render={<Button variant="outline" className="h-9" aria-label={`Reset password of ${user.username}`} />}
      >
        Reset password
      </AlertDialogTrigger>
      <AlertDialogContent>
        <fetcher.Form method="put" action={`/account/staff/${user.id}`} noValidate className="grid gap-5">
          <AlertDialogHeader>
            <AlertDialogTitle>Reset password</AlertDialogTitle>
            <AlertDialogDescription className="wrap-anywhere">
              {user.username} signs in with this password next time and can change it afterwards.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <Field
            label="New password"
            name="newPassword"
            type="password"
            autoComplete="new-password"
            hint="Use at least 8 characters"
            error={failure?.fields.newPassword}
          />
          <Field
            label="Confirm new password"
            name="confirmNewPassword"
            type="password"
            autoComplete="new-password"
            error={failure?.fields.confirmNewPassword}
          />
          <FormError failure={failure} />
          <AlertDialogFooter>
            <AlertDialogCancel type="button" className="h-10 px-4">Cancel</AlertDialogCancel>
            <Button type="submit" className="h-10 px-4" disabled={saving}>{saving ? 'Saving…' : 'Reset password'}</Button>
          </AlertDialogFooter>
        </fetcher.Form>
      </AlertDialogContent>
    </AlertDialog>
  )
}
