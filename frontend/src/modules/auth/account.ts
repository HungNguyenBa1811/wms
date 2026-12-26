import { api } from '~/shared/api'
import { fieldFailure, toFormFailure, type SaveResult } from '~/shared/forms'
import type { User } from './types'
import { checkConfirmation, checkEmail, checkNewPassword, checkUsername } from './validation'

export async function changePassword(request: Request): Promise<SaveResult<true>> {
  const { currentPassword, newPassword, confirmPassword } = await readForm(request)
  const failure = fieldFailure({
    currentPassword: currentPassword ? undefined : 'Current password is required',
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
      failure: toFormFailure(error, 'Your password may have changed. If the current one is rejected, use the new one.'),
    }
  }
}

export async function createStaff(request: Request): Promise<SaveResult<User>> {
  const { username, email, password, confirmPassword } = await readForm(request)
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
      body: JSON.stringify({ username, email, password }),
      returnTo: request.url,
    })
    return { saved }
  } catch (error) {
    return {
      failure: toFormFailure(error, 'The account may have been created. If you try again, a duplicate username is rejected.'),
    }
  }
}

async function readForm(request: Request) {
  return Object.fromEntries(await request.formData()) as Record<string, string>
}
