<script setup lang="ts" generic="T extends string | number">
const model = defineModel<T>({ required: true })

defineProps<{
  label: string
  options: readonly { value: T; label: string; count?: number }[]
}>()
</script>

<template>
  <div class="segmented" role="radiogroup" :aria-label="label">
    <button
      v-for="option in options"
      :key="String(option.value)"
      type="button"
      role="radio"
      class="segmented__option"
      :aria-checked="model === option.value"
      @click="model = option.value"
    >
      {{ option.label }}
      <span v-if="option.count !== undefined" class="segmented__count">{{ option.count }}</span>
    </button>
  </div>
</template>

<style scoped>
.segmented {
  display: inline-flex;
  flex-wrap: wrap;
  gap: 4px;
  padding: 4px;
  border-radius: var(--radius-pill);
  background: var(--color-surface-2);
}
.segmented__option {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0.45rem 0.95rem;
  border: 0;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
  cursor: pointer;
  transition:
    background var(--duration) var(--ease),
    color var(--duration) var(--ease);
}
.segmented__option:hover {
  color: var(--color-ink);
}
.segmented__option[aria-checked='true'] {
  background: var(--color-night);
  color: #fff;
}
.segmented__count {
  min-width: 20px;
  padding: 0 6px;
  border-radius: var(--radius-pill);
  background: rgb(133 145 167 / 0.2);
  font-size: var(--text-xs);
  text-align: center;
}
.segmented__option[aria-checked='true'] .segmented__count {
  background: var(--color-sun);
  color: var(--color-ink);
}
</style>
