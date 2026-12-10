import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import { authApi } from '@/api/auth'
import { installGuards, routes, safeRedirect } from './index'

vi.mock('@/api/auth', () => ({
  authApi: { getSession: vi.fn(), login: vi.fn(), register: vi.fn(), logout: vi.fn() }
}))

function makeRouter() {
  const router = createRouter({ history: createMemoryHistory(), routes })
  installGuards(router)
  return router
}

const signedIn = {
  authenticated: true,
  user: { id: '1', email: 'aiko@example.com', handle: 'aiko', displayName: 'Aiko' }
}

describe('safeRedirect', () => {
  it.each([
    ['/trips', '/trips'],
    ['/bucket-list?tag=food', '/bucket-list?tag=food'],
    ['https://evil.example', '/'],
    ['//evil.example', '/'],
    ['/\\evil.example', '/'],
    [undefined, '/'],
    [['/trips'], '/']
  ])('%s → %s', (input, expected) => {
    expect(safeRedirect(input)).toBe(expected)
  })
})

describe('navigation guards', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('sends signed-out visitors from a private page to login, remembering where they were going', async () => {
    vi.mocked(authApi.getSession).mockResolvedValue({ authenticated: false, user: null })
    const router = makeRouter()

    await router.push('/trips')

    expect(router.currentRoute.value.name).toBe('login')
    expect(router.currentRoute.value.query.redirect).toBe('/trips')
  })

  it('lets signed-out visitors browse public pages', async () => {
    vi.mocked(authApi.getSession).mockResolvedValue({ authenticated: false, user: null })
    const router = makeRouter()

    await router.push('/community')

    expect(router.currentRoute.value.name).toBe('community')
  })

  it('sends signed-in users away from the login page', async () => {
    vi.mocked(authApi.getSession).mockResolvedValue(signedIn)
    const router = makeRouter()

    await router.push('/login?redirect=/collections')

    expect(router.currentRoute.value.name).toBe('collections')
  })

  it('lets signed-in users open private pages', async () => {
    vi.mocked(authApi.getSession).mockResolvedValue(signedIn)
    const router = makeRouter()

    await router.push('/bucket-list')

    expect(router.currentRoute.value.name).toBe('bucket-list')
  })
})
