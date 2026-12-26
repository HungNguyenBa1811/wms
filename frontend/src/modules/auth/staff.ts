import { api, ApiError, loadPage, type Page } from '~/shared/api'
import { fieldFailure, toFormFailure, type SaveResult } from '~/shared/forms'
import type { User } from './types'
import { checkConfirmation, checkNewPassword } from './validation'

export async function loadStaff(request: Request): Promise<{ staff?: Page<User>; error?: string }> {
  try {
    return { staff: await loadPage<User>('/auth/staff', request) }
  } catch (error) {
    if (!(error instanceof ApiError)) throw error
    return { error: error.message }
  }
}

export async function updateStaff(id: string, request: Request): Promise<SaveResult<string>> {
  const form = await request.formData()
  const locked = form.get('locked')
  return locked === null ? resetPassword(id, form) : lock(id, locked === 'true')
}

async function lock(id: string, locked: boolean): Promise<SaveResult<string>> {
  try {
    await put(`${id}/lock`, { locked })
    return { saved: locked ? 'Account locked' : 'Account unlocked' }
  } catch (error) {
    return { failure: toFormFailure(error, 'The account may have changed. Reload to check.') }
  }
}

async function resetPassword(id: string, form: FormData): Promise<SaveResult<string>> {
  const newPassword = String(form.get('newPassword') ?? '')
  const failure = fieldFailure({
    newPassword: checkNewPassword(newPassword),
    confirmNewPassword: checkConfirmation(newPassword, String(form.get('confirmNewPassword') ?? '')),
  })
  if (failure) return { failure }
  try {
    await put(`${id}/password`, { newPassword })
    return { saved: 'Password reset' }
  } catch (error) {
    return { failure: toFormFailure(error, 'The password may have changed. Resetting it again is safe.') }
  }
}

function put(path: string, body: object) {
  return api<User | undefined>(`/auth/staff/${path}`, {
    method: 'PUT',
    body: JSON.stringify(body),
    returnTo: location.href,
  })
}
