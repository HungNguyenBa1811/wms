import { NavLink, Outlet, useLoaderData } from 'react-router'
import { changePasswordRoute, createStaffRoute, type accountRoute } from './routes'

const tabStyle = [
  'border-b-2 border-transparent px-1 pb-3 text-sm font-medium text-muted-foreground transition-colors',
  'hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring',
  'aria-[current=page]:border-primary aria-[current=page]:text-foreground',
].join(' ')

export function AccountLayout() {
  const { username, role } = useLoaderData<typeof accountRoute.loader>()

  return (
    <>
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">Account</h1>
      <p className="mt-1 text-sm wrap-anywhere text-muted-foreground">
        Signed in as {username} ({role === 'ADMIN' ? 'Admin' : 'Staff'})
      </p>
      <nav aria-label="Account" className="my-6 flex flex-wrap gap-x-6 gap-y-2 border-b md:my-8">
        <NavLink to={changePasswordRoute.path} className={tabStyle}>Change password</NavLink>
        {role === 'ADMIN' && <NavLink to={createStaffRoute.path} className={tabStyle}>Create staff account</NavLink>}
      </nav>
      <div className="max-w-md">
        <Outlet />
      </div>
    </>
  )
}
