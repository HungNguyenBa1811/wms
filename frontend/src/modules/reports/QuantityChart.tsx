import { Bar, BarChart, CartesianGrid, XAxis, YAxis } from 'recharts'
import { ChartContainer, ChartTooltip, ChartTooltipContent, type ChartConfig } from '~/shared/ui'

const config = { quantity: { label: 'Quantity', color: 'var(--chart-1)' } } satisfies ChartConfig

const axis = { tick: { fill: 'var(--muted-foreground)' }, tickLine: false, axisLine: false }
const quantityAxis = {
  ...axis,
  type: 'number',
  allowDecimals: false,
  tickFormatter: (value: number) => value.toLocaleString('en-GB'),
} as const

interface QuantityChartProps {
  title: string
  points: { label: string; quantity: number }[]
  /** Rows leave room for every label. Use them for categories, and columns for days. */
  rows?: boolean
}

export function QuantityChart({ title, points, rows = false }: QuantityChartProps) {
  return (
    <ChartContainer config={config} role="group" aria-label={title} className="aspect-auto h-64 w-full md:h-72">
      <BarChart data={points} layout={rows ? 'vertical' : 'horizontal'} margin={{ top: 8, right: rows ? 16 : 5 }}>
        <CartesianGrid vertical={rows} horizontal={!rows} />
        {rows ? (
          <XAxis {...quantityAxis} />
        ) : (
          <XAxis {...axis} dataKey="label" tickMargin={8} minTickGap={16} />
        )}
        {rows ? (
          <YAxis {...axis} type="category" dataKey="label" width="auto" interval={0} />
        ) : (
          <YAxis {...quantityAxis} width="auto" />
        )}
        <ChartTooltip content={<ChartTooltipContent />} />
        <Bar
          dataKey="quantity"
          fill="var(--color-quantity)"
          radius={rows ? [0, 4, 4, 0] : [4, 4, 0, 0]}
          maxBarSize={24}
          isAnimationActive={false}
        />
      </BarChart>
    </ChartContainer>
  )
}
