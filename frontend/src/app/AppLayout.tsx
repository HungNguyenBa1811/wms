import { NavLink, Outlet, useNavigate } from 'react-router'
import { accountRoute, loginRoute, signOut } from '~/modules/auth'
import { catalogRoute } from '~/modules/catalog'
import { inventoryLotsRoute } from '~/modules/inventory'
import { purchaseOrdersRoute } from '~/modules/purchase-orders'
import { Button } from '~/shared/ui'

const links = [
  {
    to: purchaseOrdersRoute.path,
    label: 'Orders',
    icon: 'M12 2v11m-4-4 4 4 4-4M7 5H5L2 15v5a1 1 0 0 0 1 1h18a1 1 0 0 0 1-1v-5L19 5h-2M2 15h6l1.5 2h5l1.5-2h6',
  },
  {
    to: inventoryLotsRoute.path,
    label: 'Lots',
    icon: 'm12 2 9 5v10l-9 5-9-5V7l9-5Zm0 20V12M3 7l9 5 9-5M7.5 4.5l9 5V13',
  },
  {
    to: catalogRoute.path,
    label: 'Catalog',
    icon: 'M4 4h7v7H4V4Zm9 0h7v7h-7V4ZM4 13h7v7H4v-7Zm9 0h7v7h-7v-7Z',
  },
  {
    to: accountRoute.path,
    label: 'Account',
    icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm-8 9a8 8 0 0 1 16 0',
  },
]

const itemStyle = [
  'flex w-full flex-col items-center gap-2 rounded-xl px-0.5 py-3.5 text-center text-xs leading-snug font-medium md:text-[0.8125rem]',
  'transition-colors hover:bg-sidebar-accent/60 hover:text-sidebar-accent-foreground focus-visible:outline-2 focus-visible:outline-sidebar-ring',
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

export function AppLayout() {
  const navigate = useNavigate()

  function logout() {
    signOut()
    navigate(loginRoute.path)
  }

  return (
    <div className="grid min-h-dvh grid-cols-[5rem_minmax(0,1fr)] items-start bg-sidebar md:grid-cols-[6.5rem_minmax(0,1fr)]">
      <aside className="sticky top-0 flex h-dvh flex-col items-center gap-10 overflow-y-auto px-1 pt-7 pb-4 text-sidebar-foreground md:px-2">
        <span className="grid justify-items-center gap-1 text-sm font-bold tracking-wide text-sidebar-primary">
          <svg aria-hidden="true" className="w-9" viewBox="0 0 36 32" fill="currentColor">
            <path d="M1 7 8 3l10 5.5L28 3l7 4-17 9L1 7Zm0 3 7 3.7v6.4l6.2 3.4v-6.6l3.8 2v12L1 22zm34 0-7 3.7v6.4l-6.2 3.4v-6.6L18 19v12l17-9z" />
          </svg>
          WMS
        </span>
        <nav aria-label="Main navigation" className="flex w-full flex-col gap-2.5">
          {links.map(({ to, icon, label }) => (
            <NavLink key={to} to={to} className={itemStyle}>
              <SidebarIcon path={icon} />
              {label}
            </NavLink>
          ))}
        </nav>
        <Button
          type="button"
          variant="ghost"
          className={`${itemStyle} mt-auto h-auto cursor-pointer border-0 whitespace-normal dark:hover:bg-sidebar-accent/60`}
          onClick={logout}
        >
          <SidebarIcon path="M14 4h-9a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h9M10 12h12m-5-5 5 5-5 5" />
          Sign out
        </Button>
      </aside>
      <main className="min-h-dvh min-w-0 rounded-l-3xl bg-background px-4 py-7 tabular-nums md:p-[clamp(2rem,3.5vw,4.25rem)]">
        <Outlet />
      </main>
    </div>
  )
}
