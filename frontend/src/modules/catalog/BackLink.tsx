import { Link } from 'react-router'

export function BackLink({ to, children }: { to: string; children: string }) {
  return (
    <Link
      className="mb-4 inline-block text-sm text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring"
      to={to}
    >
      <i className="fas fa-arrow-left mr-2" aria-hidden />
      {children}
    </Link>
  )
}
