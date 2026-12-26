import { useEffect, useRef } from 'react'
import { Form, useActionData, useLoaderData, useNavigation } from 'react-router'
import { Field, FormError, type SaveResult } from '~/shared/forms'
import { Button } from '~/shared/ui'
import { AccountColumns } from './AccountColumns'
import type { createStaffRoute } from './routes'
import { StaffList } from './StaffList'
import type { User } from './types'

export function CreateStaffPage() {
  const { staff, error } = useLoaderData<typeof createStaffRoute.loader>()
  return (
    <AccountColumns form={<CreateStaffForm />}>
      <StaffList staff={staff} error={error} />
    </AccountColumns>
  )
}

function CreateStaffForm() {
  const { saved, failure } = useActionData<SaveResult<User>>() ?? {}
  const submitting = useNavigation().formMethod === 'POST'
  const form = useRef<HTMLFormElement>(null)

  useEffect(() => {
    if (saved) form.current?.reset()
  }, [saved])

  return (
    <Form ref={form} method="post" noValidate className="grid gap-5">
      <h2 className="m-0 text-lg font-semibold">Create staff account</h2>
      {saved && (
        <p role="status" className="rounded-lg border bg-muted p-4 text-sm wrap-anywhere">
          <i className="fas fa-check-circle mr-2" aria-hidden />
          Created staff account {saved.username} ({saved.email}).
        </p>
      )}
      <Field
        label="Username"
        name="username"
        autoComplete="off"
        hint="3-50 letters, digits, dots, underscores or hyphens"
        error={failure?.fields.username}
      />
      <Field label="Email" name="email" type="email" autoComplete="off" error={failure?.fields.email} />
      <Field
        label="Initial password"
        name="password"
        type="password"
        autoComplete="new-password"
        hint="At least 8 characters. Staff can change it after signing in."
        error={failure?.fields.password}
      />
      <Field
        label="Confirm initial password"
        name="confirmPassword"
        type="password"
        autoComplete="new-password"
        error={failure?.fields.confirmPassword}
      />
      <FormError failure={failure} />
      <Button className="h-11 justify-self-start px-5" type="submit" disabled={submitting}>
        {submitting ? 'Creating…' : 'Create account'}
      </Button>
    </Form>
  )
}
