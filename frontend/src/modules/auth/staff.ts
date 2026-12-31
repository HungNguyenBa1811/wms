import { api, ApiError, loadPage, type Page } from '~/shared/api'
import { fieldFailure, toFormFailure, type SaveResult } from '~/shared/forms'
import { t } from '~/shared/i18n'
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
  const role = form.get('role')
  if (role !== null) {
    try {
      await put(`${id}/role`, { role })
      return { saved: t('staff.roleChanged') }
    } catch (error) {
      return { failure: toFormFailure(error, t('staff.lockUnknown')) }
    }
  }
  const locked = form.get('locked')
  return locked === null ? resetPassword(id, form) : lock(id, locked === 'true')
}

async function lock(id: string, locked: boolean): Promise<SaveResult<string>> {
  try {
    await put(`${id}/lock`, { locked })
    return { saved: locked ? t('staff.accountLocked') : t('staff.accountUnlocked') }
  } catch (error) {
    return { failure: toFormFailure(error, t('staff.lockUnknown')) }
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
    return { saved: t('staff.resetDone') }
  } catch (error) {
    return { failure: toFormFailure(error, t('staff.resetUnknown')) }
  }
}

function put(path: string, body: object) {
  return api<User | undefined>(`/auth/staff/${path}`, {
    method: 'PUT',
    body: JSON.stringify(body),
    returnTo: location.href,
  })
}
