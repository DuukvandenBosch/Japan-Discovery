import { createRouter, createWebHistory, type RouteRecordRaw, type Router } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

declare module 'vue-router' {
  interface RouteMeta {
    /** Personal pages: signed-out visitors are sent to the login page. */
    requiresAuth?: boolean
    /** Login and register: signed-in users are sent onwards. */
    guestOnly?: boolean
    /** Render without the app shell (navigation). */
    bare?: boolean
    title?: string
  }
}

export const routes: RouteRecordRaw[] = [
  { path: '/', name: 'discover', component: () => import('@/views/DiscoverView.vue'), meta: { title: 'Discover' } },
  {
    path: '/bucket-list',
    name: 'bucket-list',
    component: () => import('@/views/BucketListView.vue'),
    meta: { requiresAuth: true, title: 'Bucket list' }
  },
  {
    path: '/collections',
    name: 'collections',
    component: () => import('@/views/CollectionsView.vue'),
    meta: { requiresAuth: true, title: 'Collections' }
  },
  {
    path: '/trips',
    name: 'trips',
    component: () => import('@/views/TripsView.vue'),
    meta: { requiresAuth: true, title: 'Trips' }
  },
  { path: '/map', name: 'map', component: () => import('@/views/MapView.vue'), meta: { title: 'Map' } },
  {
    path: '/community',
    name: 'community',
    component: () => import('@/views/CommunityView.vue'),
    meta: { title: 'Community' }
  },
  {
    path: '/profile',
    name: 'profile',
    component: () => import('@/views/ProfileView.vue'),
    meta: { requiresAuth: true, title: 'Profile' }
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { guestOnly: true, bare: true, title: 'Sign in' }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/RegisterView.vue'),
    meta: { guestOnly: true, bare: true, title: 'Create account' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { title: 'Not found' }
  }
]

/**
 * Only same-site paths are accepted as a post-login destination, so a crafted
 * link like /login?redirect=https://evil.example cannot send users elsewhere.
 */
export function safeRedirect(value: unknown, fallback = '/'): string {
  if (typeof value !== 'string') return fallback
  if (!value.startsWith('/') || value.startsWith('//') || value.startsWith('/\\')) return fallback
  return value
}

/** Navigation guards. Exported separately so tests can use them with a memory history. */
export function installGuards(router: Router): void {
  router.beforeEach(async (to) => {
    const auth = useAuthStore()
    await auth.ensureLoaded()

    if (to.meta.requiresAuth && !auth.isAuthenticated) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
    if (to.meta.guestOnly && auth.isAuthenticated) {
      return safeRedirect(to.query.redirect)
    }
    return true
  })

  router.afterEach((to) => {
    document.title = to.meta.title ? `${to.meta.title} · Wanderlist` : 'Wanderlist'
  })
}

export function createAppRouter(): Router {
  const router = createRouter({
    history: createWebHistory(),
    routes,
    scrollBehavior: (_to, _from, saved) => saved ?? { top: 0 }
  })
  installGuards(router)
  return router
}
