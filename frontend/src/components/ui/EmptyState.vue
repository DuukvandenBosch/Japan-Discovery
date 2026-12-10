<script setup lang="ts">
import type { Component } from 'vue'

defineProps<{
  title: string
  description?: string
  icon?: Component
  /** Small label above the title, e.g. "Coming soon". */
  badge?: string
}>()
</script>

<template>
  <section class="empty">
    <div v-if="icon" class="empty__icon" aria-hidden="true">
      <component :is="icon" :size="28" :stroke-width="1.5" />
    </div>
    <p v-if="badge" class="empty__badge">{{ badge }}</p>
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
  background: var(--color-surface);
  border: 1px dashed var(--color-line-strong);
  border-radius: var(--radius-lg);
}
.empty__icon {
  display: grid;
  place-items: center;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: var(--color-accent-soft);
  color: var(--color-accent);
}
.empty__badge {
  padding: 2px var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--color-sage-soft);
  color: var(--color-sage);
  font-size: var(--text-xs);
  font-weight: var(--weight-medium);
}
.empty__title {
  font-size: var(--text-lg);
}
.empty__description {
  max-width: 420px;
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
