<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, type RouteLocationRaw } from 'vue-router'

const props = withDefaults(
  defineProps<{
    variant?: 'primary' | 'secondary' | 'ghost' | 'danger' | 'dark'
    size?: 'lg' | 'md' | 'sm'
    type?: 'button' | 'submit'
    /** Render as a router link instead of a button. */
    to?: RouteLocationRaw
    loading?: boolean
    disabled?: boolean
    block?: boolean
    /** Square icon-only button; pass an accessible label in the slot via .visually-hidden. */
    icon?: boolean
  }>(),
  {
    variant: 'primary',
    size: 'md',
    type: 'button',
    to: undefined,
    loading: false,
    disabled: false,
    block: false,
    icon: false
  }
)

const isDisabled = computed(() => props.disabled || props.loading)
const classes = computed(() => [
  `btn--${props.variant}`,
  `btn--${props.size}`,
  { 'btn--block': props.block, 'btn--icon': props.icon }
])
</script>

<template>
  <RouterLink v-if="to" :to="to" class="btn" :class="classes">
    <slot />
  </RouterLink>
  <button v-else :type="type" class="btn" :class="classes" :disabled="isDisabled" :aria-busy="loading || undefined">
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
  border: 1.5px solid transparent;
  border-radius: var(--radius-pill);
  font-weight: var(--weight-bold);
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--duration) var(--ease),
    border-color var(--duration) var(--ease),
    color var(--duration) var(--ease),
    transform var(--duration) var(--ease),
    box-shadow var(--duration) var(--ease);
}
.btn:active:not(:disabled) {
  transform: translateY(1px) scale(0.99);
}
.btn--lg {
  padding: 0.95rem 1.6rem;
  font-size: var(--text-md);
}
.btn--md {
  padding: 0.65rem 1.2rem;
  font-size: var(--text-sm);
}
.btn--sm {
  padding: 0.38rem 0.8rem;
  font-size: var(--text-xs);
}
.btn--icon.btn--md {
  padding: 0;
  width: 40px;
  height: 40px;
}
.btn--icon.btn--sm {
  padding: 0;
  width: 32px;
  height: 32px;
}
.btn--icon.btn--lg {
  padding: 0;
  width: 52px;
  height: 52px;
}
.btn--block {
  width: 100%;
}
.btn--primary {
  background: var(--color-primary);
  color: var(--color-on-primary);
  box-shadow: 0 6px 16px -8px rgb(14 143 134 / 0.8);
}
.btn--primary:hover:not(:disabled) {
  background: var(--color-primary-hover);
}
.btn--dark {
  background: var(--color-night);
  color: #fff;
}
.btn--dark:hover:not(:disabled) {
  background: var(--color-night-2);
}
.btn--secondary {
  background: var(--color-surface);
  border-color: var(--color-line-strong);
  color: var(--color-ink);
}
.btn--secondary:hover:not(:disabled) {
  border-color: var(--color-ink);
}
.btn--ghost {
  background: transparent;
  color: var(--color-ink-muted);
}
.btn--ghost:hover:not(:disabled) {
  background: var(--color-surface-2);
  color: var(--color-ink);
}
.btn--danger {
  background: var(--color-danger-soft);
  color: var(--color-danger);
}
.btn--danger:hover:not(:disabled) {
  background: var(--color-danger);
  color: #fff;
}
.btn:disabled {
  opacity: 0.55;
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
