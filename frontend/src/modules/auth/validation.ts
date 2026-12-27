import { t } from '~/shared/i18n'

const MAX_PASSWORD_BYTES = 72

export function checkUsername(value: string) {
  if (!value.trim()) return t('form.required', { field: t('fields.username') })
  if (value.length < 3 || value.length > 50) return t('validation.usernameLength')
  if (!/^[a-zA-Z0-9._-]+$/.test(value)) return t('validation.usernameCharacters')
}

export function checkEmail(value: string) {
  if (!value.trim()) return t('form.required', { field: t('fields.email') })
  if (value.length > 255) return t('form.tooLong', { field: t('fields.email'), max: 255 })
  if (!/^[^\s@]+@[^\s@]+$/.test(value)) return t('form.invalidEmail')
}

export function checkNewPassword(value: string) {
  if (!value.trim()) return t('form.required', { field: t('auth.password') })
  if (value.length < 8) return t('validation.passwordTooShort')
  if (new TextEncoder().encode(value).length > MAX_PASSWORD_BYTES)
    return t('validation.passwordTooLong')
}

export function checkConfirmation(password: string, confirmation: string) {
  if (password !== confirmation) return t('validation.passwordsDiffer')
}
