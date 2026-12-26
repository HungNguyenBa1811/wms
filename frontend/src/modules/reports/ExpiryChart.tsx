import { bucketLabels } from './numbers'
import { QuantityChart } from './QuantityChart'
import type { ExpirySummary } from './types'

export function ExpiryChart({ buckets }: { buckets: ExpirySummary[] }) {
  return (
    <QuantityChart
      rows
      title="Quantity by days until expiry"
      points={buckets.map((row) => ({ label: bucketLabels[row.bucket], quantity: row.totalQuantity }))}
    />
  )
}
