import { Form, useActionData, useLoaderData, useNavigation } from 'react-router'
import { Field, FormError, type SaveResult } from '~/shared/forms'
import { Button } from '~/shared/ui'
import { AccountColumns } from './AccountColumns'
import type { changePasswordRoute } from './routes'
import { SessionCard } from './SessionCard'

export function ChangePasswordPage() {
  const session = useLoaderData<typeof changePasswordRoute.loader>()
  return (
    <AccountColumns form={<ChangePasswordForm />}>
      <SessionCard session={session} />
    </AccountColumns>
  )
}

function ChangePasswordForm() {
  const { saved, failure } = useActionData<SaveResult<true>>() ?? {}
  const submitting = useNavigation().state !== 'idle'

  if (saved) {
    return (
      <p role="status">
        <i className="fas fa-check-circle mr-2" aria-hidden />
        Password changed. Use it the next time you sign in. Devices that are already signed in stay signed in until their
        session expires.
      </p>
    )
  }

  return (
    <Form method="post" noValidate className="grid gap-5">
      <h2 className="m-0 text-lg font-semibold">Change password</h2>
      <Field
        label="Current password"
        name="currentPassword"
        type="password"
        autoComplete="current-password"
        error={failure?.fields.currentPassword}
      />
      <Field
        label="New password"
        name="newPassword"
        type="password"
        autoComplete="new-password"
        hint="At least 8 characters"
        error={failure?.fields.newPassword}
      />
      <Field
        label="Confirm new password"
        name="confirmPassword"
        type="password"
        autoComplete="new-password"
        error={failure?.fields.confirmPassword}
      />
      <FormError failure={failure} />
      <Button className="h-11 justify-self-start px-5" type="submit" disabled={submitting}>
        {submitting ? 'Saving…' : 'Change password'}
      </Button>
    </Form>
  )
}
