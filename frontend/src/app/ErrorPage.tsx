import { isRouteErrorResponse, useRouteError } from 'react-router'

const messages: Record<number, string> = {
  403: 'You do not have permission to open this page',
  404: 'Page not found',
}

export function ErrorPage() {
  const error = useRouteError()
  const message = isRouteErrorResponse(error)
    ? (messages[error.status] ?? `Request failed (HTTP ${error.status})`)
    : (error as Error).message

  return (
    <p role="alert" className="p-6">
      <i className="fas fa-exclamation-triangle mr-2" aria-hidden />
      {message}
    </p>
  )
}
