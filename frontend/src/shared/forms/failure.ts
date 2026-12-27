import { ApiError } from '~/shared/api'
import { t } from '~/shared/i18n'

export interface FormFailure {
  message: string
  fields: Record<string, string>
}

export interface SaveResult<T> {
  saved?: T
  failure?: FormFailure
}

export function fieldFailure(fields: Record<string, string | undefined>): FormFailure | undefined {
  const invalid = Object.entries(fields).filter((entry): entry is [string, string] => !!entry[1])
  if (invalid.length === 0) return undefined
  return { message: t('form.check'), fields: Object.fromEntries(invalid) }
}

export function toFormFailure(error: unknown, unknownOutcomeHint = ''): FormFailure {
  if (!(error instanceof ApiError)) throw error

  const fields: Record<string, string> = {}
  const general: string[] = []
  for (const line of error.detail) {
    const [, field, reason] = /^([\w.[\]]+): (.+)$/s.exec(line) ?? []
    if (field) fields[field] ??= reason
    else general.push(line)
  }
  const failure = general.length === 0 ? fieldFailure(fields) : undefined
  if (failure) return failure

  const hint = error.outcomeUnknown ? unknownOutcomeHint : ''
  return { message: [error.message, ...general, hint].filter(Boolean).join(' '), fields }
}
