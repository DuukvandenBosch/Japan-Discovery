import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi, type CurrentUser, type LoginInput, type RegisterInput } from '@/api/auth'

/**
 * Who is signed in. Server data (places, lists, trips) belongs in TanStack Query;
 * this store only holds the session, which the router and the layout need synchronously.
 */
export const useAuthStore = defineStore('auth', () => {
  const user = ref<CurrentUser | null>(null)
  /** 'unknown' until the first session check finishes; 'offline' if the backend was unreachable. */
  const status = ref<'unknown' | 'ready' | 'offline'>('unknown')
  const isAuthenticated = computed(() => user.value !== null)

  let inFlight: Promise<void> | null = null

  async function refresh(): Promise<void> {
    try {
      const session = await authApi.getSession()
      user.value = session.user
      status.value = 'ready'
    } catch {
      user.value = null
      status.value = 'offline'
    }
  }

  /** Loads the session once; concurrent callers share the same request. */
  function ensureLoaded(): Promise<void> {
    if (status.value === 'ready') return Promise.resolve()
    inFlight ??= refresh().finally(() => (inFlight = null))
    return inFlight
  }

  async function login(input: LoginInput): Promise<void> {
    const session = await authApi.login(input)
    user.value = session.user
    status.value = 'ready'
  }

  async function register(input: RegisterInput): Promise<void> {
    const session = await authApi.register(input)
    user.value = session.user
    status.value = 'ready'
  }

  async function logout(): Promise<void> {
    try {
      await authApi.logout()
    } finally {
      user.value = null
      // Logout clears the CSRF token; fetch the session again to get a new one.
      await refresh()
    }
  }

  return { user, status, isAuthenticated, ensureLoaded, refresh, login, register, logout }
})
