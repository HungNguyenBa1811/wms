import clsx from 'clsx'
import { NavLink, Outlet, useNavigate } from 'react-router'
import { Button } from '~/components/ui/button'
import { clearToken } from '~/lib/api'

const links = [
  { to: '/purchase-orders', icon: 'fa-clipboard-list', label: 'Đơn nhập hàng' },
  { to: '/inventory-lots', icon: 'fa-boxes', label: 'Tồn theo lô' },
]

export function AppLayout() {
  const navigate = useNavigate()

  function logout() {
    clearToken()
    navigate('/login')
  }

  return (
    <div className="min-h-screen">
      <header className="flex flex-wrap items-center gap-2 border-b px-6 py-3">
        <span className="mr-4 font-semibold">WMS</span>
        <nav className="flex gap-1">
          {links.map(({ to, icon, label }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                clsx('rounded-md px-3 py-2 text-sm', isActive ? 'bg-muted font-medium' : 'text-muted-foreground')
              }
            >
              <i className={clsx('fas mr-2', icon)} aria-hidden />
              {label}
            </NavLink>
          ))}
        </nav>
        <Button variant="outline" className="ml-auto" onClick={logout}>
          <i className="fas fa-sign-out-alt" aria-hidden />
          Đăng xuất
        </Button>
      </header>
      <main className="p-6">
        <Outlet />
      </main>
    </div>
  )
}
