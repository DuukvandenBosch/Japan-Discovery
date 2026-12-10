import { QueryClient, VueQueryPlugin } from '@tanstack/vue-query'
import { createPinia } from 'pinia'
import { createApp } from 'vue'
import App from './App.vue'
import { createAppRouter } from './router'
import './styles/tokens.css'
import './styles/base.css'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: { staleTime: 30_000, retry: 1, refetchOnWindowFocus: false }
  }
})

const router = createAppRouter()
const app = createApp(App).use(createPinia()).use(router).use(VueQueryPlugin, { queryClient })

// Wait for the first navigation (which checks the session) so the right layout renders immediately.
void router.isReady().then(() => app.mount('#app'))
