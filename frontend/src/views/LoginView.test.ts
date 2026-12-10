import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import { authApi } from '@/api/auth'
import { ApiError } from '@/api/http'
import { installGuards, routes } from '@/router'
import LoginView from './LoginView.vue'

vi.mock('@/api/auth', () => ({
  authApi: { getSession: vi.fn(), login: vi.fn(), register: vi.fn(), logout: vi.fn() }
}))

async function mountLogin(path: string) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const router = createRouter({ history: createMemoryHistory(), routes })
  installGuards(router)
  await router.push(path)
  const wrapper = mount(LoginView, { global: { plugins: [pinia, router] } })
  return { wrapper, router }
}

describe('LoginView', () => {
  beforeEach(() => {
    vi.mocked(authApi.getSession).mockResolvedValue({ authenticated: false, user: null })
  })

  it('signs in and continues to the page the user wanted', async () => {
    vi.mocked(authApi.login).mockResolvedValue({
      authenticated: true,
      user: { id: '1', email: 'aiko@example.com', handle: 'aiko', displayName: 'Aiko', bio: '', profilePublic: false }
    })
    const { wrapper, router } = await mountLogin('/login?redirect=/trips')

    await wrapper.find('input[type="email"]').setValue('aiko@example.com')
    await wrapper.find('input[type="password"]').setValue('correct horse')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(authApi.login).toHaveBeenCalledWith({ email: 'aiko@example.com', password: 'correct horse' })
    // The target page is lazy-loaded, so navigation finishes a little later.
    await vi.waitFor(() => expect(router.currentRoute.value.name).toBe('trips'))
  })

  it('shows the error from the backend and stays on the page', async () => {
    vi.mocked(authApi.login).mockRejectedValue(new ApiError('Invalid email or password.', 401))
    const { wrapper, router } = await mountLogin('/login')

    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe('Invalid email or password.')
    expect(router.currentRoute.value.name).toBe('login')
  })
})
