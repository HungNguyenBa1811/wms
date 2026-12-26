export interface ErrorBody {
  message?: string
  detail?: string[]
  code?: string
  data?: unknown
}

export class ApiError extends Error {
  readonly status: number
  readonly detail: string[]
  readonly code?: string
  readonly data?: unknown

  constructor(status: number, fallback: string, body?: ErrorBody | null) {
    super(body?.message ?? fallback)
    this.name = 'ApiError'
    this.status = status
    this.detail = body?.detail ?? []
    this.code = body?.code
    this.data = body?.data
  }

  // Only a 4xx proves that the server rejected a write
  get outcomeUnknown() {
    return this.status < 400 || this.status >= 500
  }
}
