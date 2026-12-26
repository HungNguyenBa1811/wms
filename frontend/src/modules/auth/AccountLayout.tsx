import { Outlet, useLoaderData } from 'react-router'
import type { accountRoute } from './routes'

export function AccountLayout() {
  const { username, role } = useLoaderData<typeof accountRoute.loader>()

  return (
    <>
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">Account</h1>
      <p className="mt-1 text-sm wrap-anywhere text-muted-foreground">
        Signed in as {username} ({role === 'ADMIN' ? 'Admin' : 'Staff'})
      </p>
      <div className="mt-6 md:mt-8">
        <Outlet />
      </div>
    </>
  )
}
