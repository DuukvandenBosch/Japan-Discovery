import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { authApi, type CurrentUser } from '@/api/auth'
import { ApiError } from '@/api/http'
import { useAuthStore } from './auth'

vi.mock('@/api/auth', () => ({
  authApi: { getSession: vi.fn(), login: vi.fn(), register: vi.fn(), logout: vi.fn() }
}))

const aiko: CurrentUser = {
  id: '1',
  email: 'aiko@example.com',
  handle: 'aiko',
  displayName: 'Aiko',
  bio: '',
  profilePublic: false
}

describe('auth store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('loads the session only once for concurrent callers', async () => {
    vi.mocked(authApi.getSession).mockResolvedValue({ authenticated: true, user: aiko })
    const auth = useAuthStore()

    await Promise.all([auth.ensureLoaded(), auth.ensureLoaded()])
    await auth.ensureLoaded()

    expect(authApi.getSession).toHaveBeenCalledTimes(1)
    expect(auth.isAuthenticated).toBe(true)
    expect(auth.user).toEqual(aiko)
  })

  it('treats an unreachable backend as signed out and offline', async () => {
    vi.mocked(authApi.getSession).mockRejectedValue(new ApiError('offline', 0))
    const auth = useAuthStore()

    await auth.ensureLoaded()

    expect(auth.status).toBe('offline')
    expect(auth.isAuthenticated).toBe(false)
  })

  it('signs in', async () => {
    vi.mocked(authApi.login).mockResolvedValue({ authenticated: true, user: aiko })
    const auth = useAuthStore()

    await auth.login({ email: 'aiko@example.com', password: 'secret123' })

    expect(auth.user).toEqual(aiko)
  })

  it('signs out and fetches a fresh session (new CSRF token) even if logout fails', async () => {
    vi.mocked(authApi.logout).mockRejectedValue(new ApiError('boom', 500))
    vi.mocked(authApi.getSession).mockResolvedValue({ authenticated: false, user: null })
    const auth = useAuthStore()
    auth.user = aiko

    await expect(auth.logout()).rejects.toThrow('boom')

    expect(auth.user).toBeNull()
    expect(authApi.getSession).toHaveBeenCalled()
  })
})
