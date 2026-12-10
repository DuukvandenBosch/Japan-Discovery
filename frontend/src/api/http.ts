import axios, { isAxiosError } from 'axios'

/**
 * The one HTTP client for the backend. Requests go to /api on the same origin
 * (proxied by Vite in development), so the browser sends the session cookie and
 * axios copies the XSRF-TOKEN cookie into the X-XSRF-TOKEN header automatically.
 */
export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 10_000,
  withCredentials: true,
  headers: { Accept: 'application/json' }
})

/** A failed API call, normalized from the backend's RFC 9457 problem responses. */
export class ApiError extends Error {
  readonly status: number
  /** Field name → message, for form validation errors. */
  readonly fieldErrors: Record<string, string>

  constructor(message: string, status: number, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }

  /** True when the backend could not be reached at all. */
  get isNetworkError(): boolean {
    return this.status === 0
  }
}

interface ProblemBody {
  detail?: unknown
  errors?: unknown
}

function isStringRecord(value: unknown): value is Record<string, string> {
  return (
    typeof value === 'object' &&
    value !== null &&
    !Array.isArray(value) &&
    Object.values(value).every((v) => typeof v === 'string')
  )
}

export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error
  if (isAxiosError(error)) {
    if (!error.response) {
      return new ApiError("Can't reach Wanderlist right now. Check your connection and try again.", 0)
    }
    const { status } = error.response
    const body = (error.response.data ?? {}) as ProblemBody
    const fieldErrors = isStringRecord(body.errors) ? body.errors : {}
    const message =
      typeof body.detail === 'string' && body.detail.length > 0
        ? body.detail
        : status === 403
          ? 'Your session expired. Reload the page and try again.'
          : status >= 500
            ? 'Something went wrong on our side. Please try again.'
            : 'The request could not be completed.'
    return new ApiError(message, status, fieldErrors)
  }
  return new ApiError('Something unexpected happened.', -1)
}
