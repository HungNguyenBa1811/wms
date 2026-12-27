import { Link } from 'react-router'
import { formatNumber } from '~/shared/format'

interface AttentionListProps {
  items: { label: string; value: number | null; icon: string; to: string }[]
}

export function AttentionList({ items }: AttentionListProps) {
  return (
    <ul className="m-0 list-none divide-y p-0">
      {items.map(({ label, value, icon, to }) => (
        <li key={label}>
          <Link
            to={to}
            className="-mx-2 flex items-center gap-3 rounded-lg px-2 py-4 transition-colors hover:bg-muted focus-visible:outline-2 focus-visible:outline-ring"
          >
            <i className={`${icon} w-5 text-center text-muted-foreground`} aria-hidden />
            <span className="flex-1">{label}</span>
            <strong className="text-xl font-semibold">{value === null ? '—' : formatNumber(value)}</strong>
          </Link>
        </li>
      ))}
    </ul>
  )
}
