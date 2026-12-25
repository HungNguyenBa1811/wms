import { isRouteErrorResponse, useRouteError } from 'react-router'

export function ErrorPage() {
  const error = useRouteError()
  const message = isRouteErrorResponse(error)
    ? error.status === 404
      ? 'Page not found'
      : `Request failed (HTTP ${error.status})`
    : (error as Error).message

  return (
    <p role="alert" className="p-6">
      <i className="fas fa-exclamation-triangle mr-2" aria-hidden />
      {message}
    </p>
  )
}
