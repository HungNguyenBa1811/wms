import type { StockMovement } from './types'

export function Quantity({ movement }: { movement: StockMovement }) {
  return (
    <span>
      <span className="sr-only">{movement.movementType === 'IN' ? 'In' : 'Out'}</span>
      {movement.movementType === 'IN' ? '+' : '−'}
      {movement.quantity.toLocaleString('en-GB')}
    </span>
  )
}
