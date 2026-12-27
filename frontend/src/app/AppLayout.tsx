import { cn } from 'cn'
import { useEffect, useId, useLayoutEffect, useRef, useState } from 'react'
import { Outlet, useLoaderData, useLocation, useNavigate } from 'react-router'
import { loginRoute, signOut, type requireAuth } from '~/modules/auth'
import { dashboardRoute } from '~/modules/dashboard'
import { applySettings } from '~/shared/settings'
import { TooltipProvider } from '~/shared/ui'
import { Sidebar } from './Sidebar'
import { Topbar } from './Topbar'

const isWide = () => matchMedia('(min-width: 48rem)').matches

export function AppLayout() {
  const { username } = useLoaderData<typeof requireAuth>()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const sidebarId = useId()
  const main = useRef<HTMLElement>(null)
  // The dashboard and the other pages each remember their own state
  const [openOn, setOpenOn] = useState(() => ({ dashboard: isWide(), other: false }))
  const area = pathname === dashboardRoute.path ? 'dashboard' : 'other'
  const open = openOn[area]

  useLayoutEffect(() => {
    applySettings()
    const device = matchMedia('(prefers-color-scheme: dark)')
    device.addEventListener('change', applySettings)
    return () => device.removeEventListener('change', applySettings)
  }, [username])

  useEffect(() => {
    main.current?.scrollTo(0, 0)
  }, [pathname])

  function setOpen(next: boolean) {
    setOpenOn({ ...openOn, [area]: next })
  }

  // On a narrow screen the open sidebar covers the page
  function closeOverlay() {
    if (!isWide()) setOpen(false)
  }

  function logout() {
    signOut()
    navigate(loginRoute.path)
  }

  return (
    <TooltipProvider delay={200}>
      <div className="flex h-dvh flex-col bg-sidebar">
        <Topbar
          username={username}
          sidebarId={sidebarId}
          sidebarOpen={open}
          onToggle={() => setOpen(!open)}
          onSignOut={logout}
        />
        <div className="relative flex min-h-0 flex-1">
          <Sidebar id={sidebarId} open={open} onNavigate={closeOverlay} />
          <div
            className={cn(
              'absolute inset-0 z-10 bg-black/60 transition-opacity duration-250 motion-reduce:transition-none md:hidden',
              !open && 'pointer-events-none opacity-0',
            )}
            onClick={() => setOpen(false)}
          />
          <main
            ref={main}
            className="min-w-0 flex-1 overflow-y-auto rounded-tl-3xl bg-background px-4 py-7 tabular-nums has-data-fit:pb-0 md:p-[clamp(2rem,3.5vw,4.25rem)]"
          >
            <Outlet />
          </main>
        </div>
      </div>
    </TooltipProvider>
  )
}
