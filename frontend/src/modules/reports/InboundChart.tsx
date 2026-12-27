import { formatShortDate } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { QuantityChart } from './QuantityChart'
import type { InboundSummary } from './types'

export function InboundChart({ days }: { days: InboundSummary[] }) {
  const { t } = useTranslation()
  return (
    <QuantityChart
      title={t('reports.perDay')}
      points={days.map((day) => ({ label: formatShortDate(day.key), quantity: day.totalQuantity }))}
    />
  )
}
