import { cn } from 'cn'
import { Link, NavLink, useLocation } from 'react-router'
import { useTranslation } from '~/shared/i18n'
import { Tooltip, TooltipContent, TooltipTrigger } from '~/shared/ui'
import { findCurrent, getSections } from './navigation'

interface SidebarProps {
  id: string
  open: boolean
  onNavigate: () => void
}

const motion = 'duration-250 ease-out motion-reduce:transition-none'

const linkStyle = [
  'rounded-xl font-medium transition-colors hover:bg-sidebar-accent/60 hover:text-sidebar-accent-foreground',
  'focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-sidebar-ring',
  'aria-[current=page]:bg-sidebar-accent aria-[current=page]:font-semibold aria-[current=page]:text-sidebar-primary',
].join(' ')

function SidebarIcon({ path }: { path: string }) {
  return (
    <svg aria-hidden="true" className="size-6 shrink-0" viewBox="0 0 24 24" fill="none" stroke="currentColor"
      strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      <path d={path} />
    </svg>
  )
}

export function Sidebar({ id, open, onNavigate }: SidebarProps) {
  const { t } = useTranslation()
  const location = useLocation()
  const itemStyle = `flex h-10 w-full items-center justify-start gap-4 overflow-hidden px-3 text-sm ${linkStyle}`
  const labelStyle = cn('whitespace-nowrap transition-opacity', motion, !open && 'opacity-0')

  return (
    // On a narrow screen only the inner panel grows, so it covers the page instead of moving it
    <div className={cn('z-20 w-18 shrink-0 transition-[width]', motion, open && 'md:w-60')}>
      <aside
        id={id}
        className={cn(
          'flex h-full w-18 flex-col overflow-hidden bg-sidebar text-sidebar-foreground transition-[width]',
          motion,
          open && 'w-60',
        )}
      >
        <nav
          aria-label={t('app.mainNavigation')}
          className="flex min-h-0 flex-1 flex-col gap-0.5 overflow-x-hidden overflow-y-auto px-3 pt-2 pb-4 [scrollbar-color:var(--sidebar-accent)_transparent] [scrollbar-width:thin]"
        >
          {getSections().map(({ to, icon, label, children }) => (
            <div key={to}>
              <Tooltip disabled={open}>
                <TooltipTrigger
                  render={
                    <NavLink
                      to={to}
                      aria-current={open && children ? 'false' : 'page'}
                      className={itemStyle}
                      onClick={onNavigate}
                    />
                  }
                >
                  <SidebarIcon path={icon} />
                  <span className={labelStyle}>{label}</span>
                </TooltipTrigger>
                <TooltipContent side="right">{label}</TooltipContent>
              </Tooltip>
              {children && (
                <div
                  role="group"
                  aria-label={label}
                  inert={!open}
                  className={cn(
                    'grid transition-[grid-template-rows,opacity]',
                    motion,
                    open ? 'grid-rows-[1fr]' : 'grid-rows-[0fr] opacity-0',
                  )}
                >
                  <div className="min-h-0 overflow-hidden">
                    <div className="my-1 ml-6 grid border-l border-sidebar-border pl-4 whitespace-nowrap">
                      {children.map((child) => (
                        <Link
                          key={child.to}
                          to={child.to}
                          aria-current={child === findCurrent(children, location) ? 'page' : undefined}
                          className={`${linkStyle} px-3 py-1 text-sm`}
                          onClick={onNavigate}
                        >
                          {child.label}
                        </Link>
                      ))}
                    </div>
                  </div>
                </div>
              )}
            </div>
          ))}
        </nav>
      </aside>
    </div>
  )
}
