<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, type RouteLocationRaw } from 'vue-router'

const props = withDefaults(
  defineProps<{
    variant?: 'primary' | 'secondary' | 'ghost'
    size?: 'md' | 'sm'
    type?: 'button' | 'submit'
    /** Render as a router link instead of a button. */
    to?: RouteLocationRaw
    loading?: boolean
    disabled?: boolean
    block?: boolean
  }>(),
  { variant: 'primary', size: 'md', type: 'button', to: undefined, loading: false, disabled: false, block: false }
)

const isDisabled = computed(() => props.disabled || props.loading)
</script>

<template>
  <RouterLink v-if="to" :to="to" class="btn" :class="[`btn--${variant}`, `btn--${size}`, { 'btn--block': block }]">
    <slot />
  </RouterLink>
  <button
    v-else
    :type="type"
    class="btn"
    :class="[`btn--${variant}`, `btn--${size}`, { 'btn--block': block }]"
    :disabled="isDisabled"
    :aria-busy="loading || undefined"
  >
    <span v-if="loading" class="btn__spinner" aria-hidden="true" />
    <slot />
  </button>
</template>

<style scoped>
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  border: 1px solid transparent;
  border-radius: var(--radius-pill);
  font-weight: var(--weight-medium);
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--duration) var(--ease),
    border-color var(--duration) var(--ease),
    color var(--duration) var(--ease);
}
.btn--md {
  padding: 0.7rem 1.35rem;
  font-size: var(--text-sm);
}
.btn--sm {
  padding: 0.4rem 0.9rem;
  font-size: var(--text-xs);
}
.btn--block {
  width: 100%;
}
.btn--primary {
  background: var(--color-ink);
  color: var(--color-surface);
}
.btn--primary:hover:not(:disabled) {
  background: #2e4440;
}
.btn--secondary {
  background: var(--color-surface);
  border-color: var(--color-line-strong);
}
.btn--secondary:hover:not(:disabled) {
  border-color: var(--color-ink);
}
.btn--ghost {
  background: transparent;
  color: var(--color-ink-muted);
}
.btn--ghost:hover:not(:disabled) {
  background: var(--color-surface-sunken);
  color: var(--color-ink);
}
.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.btn__spinner {
  width: 0.9em;
  height: 0.9em;
  border: 2px solid currentColor;
  border-right-color: transparent;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
