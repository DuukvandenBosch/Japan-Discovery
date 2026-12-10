import { AxiosError, AxiosHeaders, type AxiosResponse } from 'axios'
import { describe, expect, it } from 'vitest'
import { ApiError, toApiError } from './http'

function axiosErrorWith(status: number, data: unknown): AxiosError {
  const config = { headers: new AxiosHeaders() }
  const response = { status, data, statusText: '', headers: {}, config } as AxiosResponse
  return new AxiosError('Request failed', 'ERR_BAD_RESPONSE', config, null, response)
}

describe('toApiError', () => {
  it('uses the problem detail and field errors from the backend', () => {
    const error = toApiError(
      axiosErrorWith(400, { detail: 'Some fields are invalid.', errors: { email: 'Enter a valid email address.' } })
    )
    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(400)
    expect(error.message).toBe('Some fields are invalid.')
    expect(error.fieldErrors).toEqual({ email: 'Enter a valid email address.' })
  })

  it('recognises an unreachable backend', () => {
    const error = toApiError(new AxiosError('Network Error', 'ERR_NETWORK'))
    expect(error.isNetworkError).toBe(true)
    expect(error.message).toMatch(/can't reach/i)
  })

  it('falls back to a friendly message for server errors without a body', () => {
    expect(toApiError(axiosErrorWith(502, '')).message).toMatch(/our side/i)
  })

  it('ignores malformed field errors', () => {
    expect(toApiError(axiosErrorWith(400, { errors: ['nope'] })).fieldErrors).toEqual({})
  })
})
