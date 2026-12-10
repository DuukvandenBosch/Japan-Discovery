<script setup lang="ts">
import type { Component } from 'vue'

withDefaults(
  defineProps<{
    title: string
    description?: string
    icon?: Component
    compact?: boolean
  }>(),
  { description: undefined, icon: undefined, compact: false }
)
</script>

<template>
  <section class="empty" :class="{ 'empty--compact': compact }">
    <div v-if="icon" class="empty__icon" aria-hidden="true">
      <component :is="icon" :size="compact ? 22 : 28" :stroke-width="2" />
    </div>
    <h2 class="empty__title">{{ title }}</h2>
    <p v-if="description" class="empty__description">{{ description }}</p>
    <div v-if="$slots.default" class="empty__actions">
      <slot />
    </div>
  </section>
</template>

<style scoped>
.empty {
  display: grid;
  justify-items: center;
  gap: var(--space-3);
  padding: var(--space-8) var(--space-5);
  text-align: center;
  background: radial-gradient(circle at 50% 0%, var(--color-primary-soft), transparent 60%), var(--color-surface);
  border: 1.5px dashed var(--color-line-strong);
  border-radius: var(--radius-lg);
}
.empty--compact {
  padding: var(--space-6) var(--space-4);
}
.empty__icon {
  display: grid;
  place-items: center;
  width: 60px;
  height: 60px;
  border-radius: 18px;
  background: var(--color-night);
  color: var(--color-sun);
  transform: rotate(-6deg);
}
.empty--compact .empty__icon {
  width: 46px;
  height: 46px;
  border-radius: 14px;
}
.empty__title {
  font-size: var(--text-xl);
}
.empty--compact .empty__title {
  font-size: var(--text-lg);
}
.empty__description {
  max-width: 440px;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
}
.empty__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: var(--space-2);
  margin-top: var(--space-2);
}
</style>
