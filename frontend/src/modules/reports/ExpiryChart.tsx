import { useTranslation } from '~/shared/i18n'
import { QuantityChart } from './QuantityChart'
import type { ExpirySummary } from './types'

export function ExpiryChart({ buckets }: { buckets: ExpirySummary[] }) {
  const { t } = useTranslation()
  return (
    <QuantityChart
      rows
      title={t('reports.expiryChart')}
      points={buckets.map((row) => ({ label: t(`reports.buckets.${row.bucket}`), quantity: row.totalQuantity }))}
    />
  )
}
