<script setup lang="ts">
import { CircleCheck, Info, TriangleAlert, X } from 'lucide-vue-next'
import { dismiss, toasts } from '@/composables/useToast'

const ICONS = { success: CircleCheck, error: TriangleAlert, info: Info }
</script>

<template>
  <div class="toasts" aria-live="polite">
    <TransitionGroup name="toast">
      <div v-for="toast in toasts" :key="toast.id" class="toast" :class="`toast--${toast.tone}`" role="status">
        <component :is="ICONS[toast.tone]" :size="18" aria-hidden="true" />
        <span class="toast__message">{{ toast.message }}</span>
        <button type="button" class="toast__close" @click="dismiss(toast.id)">
          <X :size="16" aria-hidden="true" />
          <span class="visually-hidden">Dismiss</span>
        </button>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.toasts {
  position: fixed;
  z-index: 1000;
  left: 50%;
  bottom: calc(var(--tabbar-height) + var(--space-4) + env(safe-area-inset-bottom));
  transform: translateX(-50%);
  display: grid;
  gap: var(--space-2);
  width: min(440px, calc(100vw - 24px));
  pointer-events: none;
}
.toast {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-3) var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--color-night);
  color: #fff;
  box-shadow: var(--shadow-lg);
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
  pointer-events: auto;
}
.toast--success svg:first-child {
  color: #5eead4;
}
.toast--error {
  background: var(--color-danger);
}
.toast--info svg:first-child {
  color: var(--color-sun);
}
.toast__message {
  flex: 1;
}
.toast__close {
  display: grid;
  place-items: center;
  padding: 4px;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: inherit;
  opacity: 0.7;
  cursor: pointer;
}
.toast__close:hover {
  opacity: 1;
}
.toast-enter-active,
.toast-leave-active {
  transition: all 220ms var(--ease);
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(12px);
}
@media (min-width: 900px) {
  .toasts {
    bottom: var(--space-6);
  }
}
</style>
