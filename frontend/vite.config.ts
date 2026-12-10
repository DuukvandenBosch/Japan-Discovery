import { fileURLToPath, URL } from 'node:url'
import vue from '@vitejs/plugin-vue'
import { defineConfig, loadEnv } from 'vite'

// One .env at the repository root serves docker compose, the backend and Vite.
const envDir = fileURLToPath(new URL('..', import.meta.url))

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, envDir, '')
  const backend = `http://localhost:${env.BACKEND_PORT || '8080'}`

  return {
    envDir,
    plugins: [vue()],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
    },
    server: {
      port: 5173,
      // Same-origin API calls: session and CSRF cookies just work, no CORS needed.
      proxy: { '/api': backend }
    },
    test: {
      environment: 'jsdom',
      globals: true,
      restoreMocks: true
    }
  }
})
