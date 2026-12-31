import { useEffect, useRef } from 'react'
import { Form, useActionData, useLoaderData, useNavigation } from 'react-router'
import { Field, FormColumns, FormError, type SaveResult } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button } from '~/shared/ui'
import type { createStaffRoute } from './routes'
import { RoleSelect } from './RoleSelect'
import { StaffList } from './StaffList'
import type { User } from './types'

export function CreateStaffPage() {
  const { staff, error } = useLoaderData<typeof createStaffRoute.loader>()
  return (
    <FormColumns fit form={<CreateStaffForm />}>
      <StaffList staff={staff} error={error} />
    </FormColumns>
  )
}

function CreateStaffForm() {
  const { t } = useTranslation()
  const { saved, failure } = useActionData<SaveResult<User>>() ?? {}
  const submitting = useNavigation().formMethod === 'POST'
  const form = useRef<HTMLFormElement>(null)

  useEffect(() => {
    if (saved) form.current?.reset()
  }, [saved])

  return (
    <Form ref={form} method="post" noValidate className="grid gap-5">
      <h2 className="m-0 text-lg font-semibold">{t('staff.create')}</h2>
      {saved && (
        <p role="status" className="rounded-lg border bg-muted p-4 text-sm wrap-anywhere">
          <i className="fas fa-check-circle mr-2" aria-hidden />
          {t('staff.created', { username: saved.username, email: saved.email })}
        </p>
      )}
      <Field
        label={t('fields.username')}
        name="username"
        autoComplete="off"
        hint={t('staff.usernameHint')}
        error={failure?.fields.username}
      />
      <Field
        label={t('fields.email')}
        name="email"
        type="email"
        autoComplete="off"
        error={failure?.fields.email}
      />
      <label className="grid gap-2 text-sm font-medium">
        {t('auth.role')}
        <RoleSelect />
        {failure?.fields.role && <span role="alert" className="text-destructive">{failure.fields.role}</span>}
      </label>
      <Field
        label={t('staff.initialPassword')}
        name="password"
        type="password"
        autoComplete="new-password"
        hint={t('staff.initialPasswordHint')}
        error={failure?.fields.password}
      />
      <Field
        label={t('staff.confirmInitialPassword')}
        name="confirmPassword"
        type="password"
        autoComplete="new-password"
        error={failure?.fields.confirmPassword}
      />
      <FormError failure={failure} />
      <Button className="h-11 justify-self-start px-5" type="submit" disabled={submitting}>
        {submitting ? t('staff.creating') : t('staff.createAction')}
      </Button>
    </Form>
  )
}
