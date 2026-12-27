interface ErrorText {
  icon: string
  title: string
  help: string
  /** The same request may work later */
  retry?: boolean
}

const unavailable: ErrorText = {
  icon: 'fas fa-plug',
  title: 'A service is not responding',
  help: 'It may be starting or down for a moment, but other pages may still work.',
  retry: true,
}

const texts: Record<number, ErrorText> = {
  // The API client uses 0 when no answer arrived
  0: {
    icon: 'fas fa-wifi',
    title: 'Cannot reach the server',
    help: 'Check your connection, then try again.',
    retry: true,
  },
  400: {
    icon: 'fas fa-filter',
    title: 'This address is not valid',
    help: 'A filter or value in the address was not accepted, so open the page again from the menu.',
  },
  403: {
    icon: 'fas fa-lock',
    title: 'You do not have permission to open this page',
    help: 'Ask an admin if you need access.',
  },
  404: {
    icon: 'fas fa-search',
    title: 'Page not found',
    help: 'The address may be wrong, or the record may have been deleted.',
  },
  409: {
    icon: 'fas fa-random',
    title: 'The data has changed',
    help: 'Someone else may have changed this record, so load it again to see the current state.',
    retry: true,
  },
  429: {
    icon: 'fas fa-hourglass-half',
    title: 'Too many requests',
    help: 'Wait a moment, then try again.',
    retry: true,
  },
  502: unavailable,
  503: unavailable,
  504: unavailable,
}

const clientError: ErrorText = {
  icon: 'fas fa-exclamation-triangle',
  title: 'The request was not accepted',
  help: 'Open the page again from the menu.',
}

const serverError: ErrorText = {
  icon: 'fas fa-server',
  title: 'Something went wrong on the server',
  help: 'Try again, and tell an admin if it keeps happening.',
  retry: true,
}

const pageError: ErrorText = {
  icon: 'fas fa-bug',
  title: 'Something went wrong on this page',
  help: 'Load it again, and tell an admin if it keeps happening.',
  retry: true,
}

/** No status means that the page itself failed, not a request */
export function describeError(status?: number): ErrorText {
  if (status === undefined) return pageError
  return texts[status] ?? (status >= 500 ? serverError : clientError)
}
