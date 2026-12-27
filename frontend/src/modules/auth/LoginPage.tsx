import { Form, useActionData, useNavigation } from 'react-router'
import { Field, FormError, type FormFailure } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button, Card, CardContent, CardHeader, CardTitle } from '~/shared/ui'

export function LoginPage() {
  const { t } = useTranslation()
  const failure = useActionData<FormFailure>()
  const submitting = useNavigation().state !== 'idle'

  return (
    <div className="grid min-h-screen place-items-center p-6">
      <Card className="w-full max-w-sm [--card-spacing:--spacing(6)]">
        <CardHeader>
          <CardTitle className="text-xl font-semibold">{t('auth.signInTitle')}</CardTitle>
        </CardHeader>
        <CardContent>
          <Form method="post" className="grid gap-4">
            <Field
              label={t('fields.username')}
              name="username"
              autoComplete="username"
              required
              error={failure?.fields.username}
            />
            <Field
              label={t('auth.password')}
              name="password"
              type="password"
              autoComplete="current-password"
              required
              error={failure?.fields.password}
            />
            <FormError failure={failure} />
            <Button className="mt-2 h-11" type="submit" disabled={submitting}>
              <i className="fas fa-sign-in-alt" aria-hidden />
              {submitting ? t('auth.signingIn') : t('auth.signIn')}
            </Button>
          </Form>
        </CardContent>
      </Card>
    </div>
  )
}
