import { Form, useActionData, useLoaderData, useNavigation } from 'react-router'
import { Field, FormColumns, FormError, type SaveResult } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button } from '~/shared/ui'
import type { changePasswordRoute } from './routes'
import { SessionCard } from './SessionCard'

export function ChangePasswordPage() {
  const session = useLoaderData<typeof changePasswordRoute.loader>()
  return (
    <FormColumns form={<ChangePasswordForm />}>
      <SessionCard session={session} />
    </FormColumns>
  )
}

function ChangePasswordForm() {
  const { t } = useTranslation()
  const { saved, failure } = useActionData<SaveResult<true>>() ?? {}
  const submitting = useNavigation().state !== 'idle'

  if (saved) {
    return (
      <p role="status">
        <i className="fas fa-check-circle mr-2" aria-hidden />
        {t('auth.passwordChanged')}
      </p>
    )
  }

  return (
    <Form method="post" noValidate className="grid gap-5">
      <h2 className="m-0 text-lg font-semibold">{t('auth.changePassword')}</h2>
      <Field
        label={t('auth.currentPassword')}
        name="currentPassword"
        type="password"
        autoComplete="current-password"
        error={failure?.fields.currentPassword}
      />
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
        name="confirmPassword"
        type="password"
        autoComplete="new-password"
        error={failure?.fields.confirmPassword}
      />
      <FormError failure={failure} />
      <Button className="h-11 justify-self-start px-5" type="submit" disabled={submitting}>
        {submitting ? t('common.saving') : t('auth.changePassword')}
      </Button>
    </Form>
  )
}
