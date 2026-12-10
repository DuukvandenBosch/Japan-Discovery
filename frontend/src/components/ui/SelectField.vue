<script setup lang="ts" generic="T extends string | number">
import { useId } from 'vue'

const model = defineModel<T>({ required: true })

withDefaults(
  defineProps<{
    label: string
    options: readonly { value: T; label: string }[]
    hint?: string
    error?: string
    hideLabel?: boolean
  }>(),
  { hint: undefined, error: undefined, hideLabel: false }
)

const id = useId()
</script>

<template>
  <div class="field" :class="{ 'field--invalid': error }">
    <label :for="id" class="field__label" :class="{ 'visually-hidden': hideLabel }">{{ label }}</label>
    <select
      :id="id"
      v-model="model"
      class="field__input"
      :aria-invalid="error ? true : undefined"
      :aria-describedby="error || hint ? `${id}-help` : undefined"
    >
      <option v-for="option in options" :key="String(option.value)" :value="option.value">{{ option.label }}</option>
    </select>
    <p v-if="error" :id="`${id}-help`" class="field__error">{{ error }}</p>
    <p v-else-if="hint" :id="`${id}-help`" class="field__hint">{{ hint }}</p>
  </div>
</template>

<style scoped>
.field {
  display: grid;
  gap: 6px;
  min-width: 0;
}
.field__label {
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
.field__input {
  width: 100%;
  min-height: 46px;
  padding: 0.6rem 2.2rem 0.6rem 0.9rem;
  appearance: none;
  background:
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='12' height='8' fill='none'%3E%3Cpath stroke='%2346546e' stroke-width='2' d='m1 1.5 5 5 5-5'/%3E%3C/svg%3E")
      no-repeat right 0.9rem center,
    var(--color-surface);
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-sm);
  cursor: pointer;
}
.field__input:focus-visible {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 4px rgb(14 143 134 / 0.15);
}
.field__hint {
  font-size: var(--text-xs);
  color: var(--color-ink-subtle);
}
.field__error {
  font-size: var(--text-xs);
  color: var(--color-danger);
  font-weight: var(--weight-semibold);
}
</style>
