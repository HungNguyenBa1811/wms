import { NavLink } from 'react-router'

const tabStyle = [
  'border-b-2 border-transparent px-1 pb-3 text-sm font-medium text-muted-foreground transition-colors',
  'hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring',
  'aria-[current=page]:border-primary aria-[current=page]:text-foreground',
].join(' ')

export function SectionTabs({ label, links }: { label: string; links: { to: string; label: string }[] }) {
  return (
    <nav aria-label={label} className="flex flex-wrap gap-x-6 gap-y-2 border-b">
      {links.map((link) => (
        <NavLink key={link.to} to={link.to} className={tabStyle}>{link.label}</NavLink>
      ))}
    </nav>
  )
}
