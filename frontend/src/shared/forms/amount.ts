import { t } from '~/shared/i18n'

/** An amount of money, zero included */
export function checkAmount(value: string) {
  if (!/^\d+(\.\d+)?$/.test(value)) return t('validation.priceFormat')
  if (!/^\d{1,13}(\.\d{1,2})?$/.test(value)) return t('validation.priceDigits')
}
