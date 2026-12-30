import { Form, useActionData, useNavigation } from 'react-router'
import { Field, FormError, PasswordField, type FormFailure } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button, Logo } from '~/shared/ui'
import dunes from './login-dunes.webp'

export function LoginPage() {
  const { t } = useTranslation()
  const failure = useActionData<FormFailure>()
  const submitting = useNavigation().state !== 'idle'

  return (
    <main className="login grid min-h-dvh place-items-center bg-background p-4 text-foreground sm:p-8">
      <div className="grid w-full max-w-md rounded-2xl bg-card p-3 shadow-2xl lg:min-h-[min(44rem,calc(100dvh-4rem))] lg:max-w-6xl lg:grid-cols-2">
        <div className="relative flex h-40 flex-col justify-between overflow-hidden rounded-xl p-5 text-white lg:h-auto lg:p-7">
          <img src={dunes} alt="" className="absolute inset-0 size-full object-cover object-[50%_35%]" />
          <div className="relative flex items-center gap-2.5 text-lg font-bold tracking-wide">
            <Logo />
            WMS
          </div>
          <p className="relative mx-auto mb-6 max-w-sm text-center text-3xl leading-snug text-balance max-lg:hidden">
            {t('auth.tagline')}
          </p>
        </div>
        <div className="mx-auto flex w-full max-w-md flex-col justify-center px-3 py-8 sm:px-6">
          <h1 className="mb-8 text-3xl font-medium tracking-tight text-balance lg:mb-10 lg:text-4xl">
            {t('auth.signInTitle')}
          </h1>
          <Form method="post" className="grid gap-5">
            <Field
              className="h-12 px-4"
              label={t('fields.username')}
              name="username"
              autoComplete="username"
              autoCapitalize="none"
              spellCheck={false}
              autoFocus
              required
              error={failure?.fields.username}
            />
            <PasswordField
              className="h-12 pl-4"
              label={t('auth.password')}
              name="password"
              autoComplete="current-password"
              required
              error={failure?.fields.password}
            />
            <FormError failure={failure} />
            <Button className="mt-3 h-12 text-base" type="submit" disabled={submitting}>
              {submitting ? t('auth.signingIn') : t('auth.signIn')}
            </Button>
          </Form>
        </div>
      </div>
    </main>
  )
}
