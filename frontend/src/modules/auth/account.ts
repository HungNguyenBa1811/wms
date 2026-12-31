import { api } from '~/shared/api'
import { fieldFailure, toFormFailure, type SaveResult } from '~/shared/forms'
import { t } from '~/shared/i18n'
import type { User } from './types'
import { checkConfirmation, checkEmail, checkNewPassword, checkUsername } from './validation'

export async function changePassword(request: Request): Promise<SaveResult<true>> {
  const { currentPassword, newPassword, confirmPassword } = await readForm(request)
  const failure = fieldFailure({
    currentPassword: currentPassword ? undefined : t('form.required', { field: t('auth.currentPassword') }),
    newPassword: checkNewPassword(newPassword),
    confirmPassword: checkConfirmation(newPassword, confirmPassword),
  })
  if (failure) return { failure }

  try {
    await api<void>('/auth/password', {
      method: 'PUT',
      body: JSON.stringify({ currentPassword, newPassword }),
      returnTo: request.url,
    })
    return { saved: true }
  } catch (error) {
    return {
      failure: toFormFailure(error, t('auth.passwordUnknown')),
    }
  }
}

export async function createStaff(request: Request): Promise<SaveResult<User>> {
  const { username, email, role, password, confirmPassword } = await readForm(request)
  const failure = fieldFailure({
    username: checkUsername(username),
    email: checkEmail(email),
    password: checkNewPassword(password),
    confirmPassword: checkConfirmation(password, confirmPassword),
  })
  if (failure) return { failure }

  try {
    const saved = await api<User>('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ username, email, role, password }),
      returnTo: request.url,
    })
    return { saved }
  } catch (error) {
    return {
      failure: toFormFailure(error, t('staff.createUnknown')),
    }
  }
}

async function readForm(request: Request) {
  return Object.fromEntries(await request.formData()) as Record<string, string>
}
