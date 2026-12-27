export function formatDateTime(value: string) {
  return new Date(value).toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
}

export function formatDate(value: string) {
  return new Date(value).toLocaleDateString('en-GB', { dateStyle: 'medium', timeZone: 'UTC' })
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

export function formatMoney(value: number) {
  return value.toLocaleString('en-GB', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
