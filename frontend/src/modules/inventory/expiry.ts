import { formatDate, localDay } from '~/shared/format'

const DUE_SOON_DAYS = 30

export const formatExpiry = (date: string | null) => (date ? formatDate(date) : 'No expiry date')

// Values for expiryBefore, which excludes the day itself. A lot can still be used on its expiry date.
export const expired = () => localDay()
export const dueSoon = () => localDay(DUE_SOON_DAYS + 1)
