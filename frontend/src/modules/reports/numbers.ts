import type { ExpiryBucket } from './types'

export const bucketLabels: Record<ExpiryBucket, string> = {
  EXPIRED: 'Expired',
  WITHIN_30_DAYS: '0-30 days',
  WITHIN_60_DAYS: '31-60 days',
  WITHIN_90_DAYS: '61-90 days',
  LATER: 'Over 90 days',
  NO_EXPIRY: 'No expiry date',
}

export const count = (value: number) => value.toLocaleString('en-GB')

export const sum = <T>(rows: T[], valueOf: (row: T) => number) => rows.reduce((total, row) => total + valueOf(row), 0)

export const share = (part: number, total: number) =>
  total === 0 ? '—' : (part / total).toLocaleString('en-GB', { style: 'percent', maximumFractionDigits: 1 })

export function leadTime(hours: number | null) {
  if (hours === null) return '—'
  return hours < 48 ? `${hours.toFixed(1)} hours` : `${(hours / 24).toFixed(1)} days`
}
