import { reactive } from 'vue'
import { toApiError } from '@/api/http'

export interface Toast {
  id: number
  message: string
  tone: 'success' | 'error' | 'info'
}

/** App-wide toasts; rendered once by ToastHost in the shell. */
export const toasts = reactive<Toast[]>([])
let nextId = 1

function push(message: string, tone: Toast['tone']) {
  const id = nextId++
  toasts.push({ id, message, tone })
  setTimeout(() => dismiss(id), tone === 'error' ? 6000 : 3500)
}

export function dismiss(id: number) {
  const index = toasts.findIndex((t) => t.id === id)
  if (index >= 0) toasts.splice(index, 1)
}

export function useToast() {
  return {
    success: (message: string) => push(message, 'success'),
    info: (message: string) => push(message, 'info'),
    error: (error: unknown) => push(typeof error === 'string' ? error : toApiError(error).message, 'error')
  }
}
