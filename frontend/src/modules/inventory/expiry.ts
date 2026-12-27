import { formatDate, localDay } from '~/shared/format'

export const formatExpiry = (date: string | null) => (date ? formatDate(date) : 'No expiry date')

// Values for expiryBefore, which excludes the day itself. A lot can still be used on its expiry date.
const dueWithin = (days: number) => localDay(days + 1)
export const expired = () => localDay()
export const dueSoon = () => dueWithin(30)

export const expiryChoices = () => [
  { value: expired(), label: 'Expired' },
  ...[30, 60, 90].map((days) => ({ value: dueWithin(days), label: `Expired or due in ${days} days` })),
]
