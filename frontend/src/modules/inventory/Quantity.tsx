import { formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import type { StockMovement } from './types'

export function Quantity({ movement }: { movement: StockMovement }) {
  const { t } = useTranslation()
  return (
    <span>
      <span className="sr-only">{movement.movementType === 'IN' ? t('lots.in') : t('lots.out')}</span>
      {movement.movementType === 'IN' ? '+' : '−'}
      {formatNumber(movement.quantity)}
    </span>
  )
}
