import { formatNumber } from '~/shared/format'
import { t } from '~/shared/i18n'

export const sum = <T>(rows: T[], valueOf: (row: T) => number) => rows.reduce((total, row) => total + valueOf(row), 0)

export const share = (part: number, total: number) =>
  total === 0 ? '—' : formatNumber(part / total, { style: 'percent', maximumFractionDigits: 1 })

export function leadTime(hours: number | null) {
  if (hours === null) return '—'
  const oneDecimal = (value: number) => formatNumber(value, { minimumFractionDigits: 1, maximumFractionDigits: 1 })
  return hours < 48
    ? t('reports.hours', { value: oneDecimal(hours) })
    : t('reports.days', { value: oneDecimal(hours / 24) })
}
