import type { Choice } from '~/shared/filters'
import { formatDate, localDay } from '~/shared/format'
import { t } from '~/shared/i18n'

export const formatExpiry = (date: string | null) => (date ? formatDate(date) : t('lots.noExpiry'))

// Values for expiryBefore, which excludes the day itself. A lot can still be used on its expiry date.
export const dueWithin = (days: number) => localDay(days + 1)
export const expired = () => localDay()
export const dueSoon = () => dueWithin(30)

export const dueDays = [30, 60, 90]

export const expiryChoices = (): Choice[] => [
  { value: expired(), label: t('lots.expired') },
  ...dueDays.map((days) => ({ value: dueWithin(days), label: t('lots.due', { days }) })),
]
