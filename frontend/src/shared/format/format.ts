import { getLocale } from '~/shared/i18n'

export function formatDateTime(value: string) {
  return new Date(value).toLocaleString(getLocale(), { dateStyle: 'medium', timeStyle: 'short' })
}

export function formatDate(value: string) {
  return new Date(value).toLocaleDateString(getLocale(), { dateStyle: 'medium', timeZone: 'UTC' })
}

/** Day and month, for a chart axis */
export function formatShortDate(value: string) {
  return new Date(value).toLocaleDateString(getLocale(), { day: 'numeric', month: 'short', timeZone: 'UTC' })
}

/** Today plus the given days, as the API writes dates */
export function localDay(offset = 0) {
  const day = new Date()
  day.setDate(day.getDate() + offset)
  return dayOf(day)
}

export function dayOf(day: Date) {
  const part = (value: number) => String(value).padStart(2, '0')
  return `${day.getFullYear()}-${part(day.getMonth() + 1)}-${part(day.getDate())}`
}

export function formatNumber(value: number, options?: Intl.NumberFormatOptions) {
  return value.toLocaleString(getLocale(), options)
}

export function formatMoney(value: number) {
  return formatNumber(value, { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
