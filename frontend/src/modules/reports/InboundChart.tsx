import { QuantityChart } from './QuantityChart'
import type { InboundSummary } from './types'

const shortDay = (day: string) =>
  new Date(day).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', timeZone: 'UTC' })

export function InboundChart({ days }: { days: InboundSummary[] }) {
  return (
    <QuantityChart
      title="Quantity received per day"
      points={days.map((day) => ({ label: shortDay(day.key), quantity: day.totalQuantity }))}
    />
  )
}
