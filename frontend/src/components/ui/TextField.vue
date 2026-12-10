<script setup lang="ts">
import { useId } from 'vue'

const model = defineModel<string>({ required: true })

withDefaults(
  defineProps<{
    label: string
    type?: 'text' | 'email' | 'password' | 'search'
    autocomplete?: string
    hint?: string
    error?: string
    required?: boolean
  }>(),
  { type: 'text', autocomplete: 'off', hint: undefined, error: undefined, required: false }
)

const id = useId()
</script>

<template>
  <div class="field" :class="{ 'field--invalid': error }">
    <label :for="id" class="field__label">{{ label }}</label>
    <input
      :id="id"
      v-model="model"
      class="field__input"
      :type="type"
      :autocomplete="autocomplete"
      :required="required"
      :aria-invalid="error ? true : undefined"
      :aria-describedby="error || hint ? `${id}-help` : undefined"
    />
    <p v-if="error" :id="`${id}-help`" class="field__error">{{ error }}</p>
    <p v-else-if="hint" :id="`${id}-help`" class="field__hint">{{ hint }}</p>
  </div>
</template>

<style scoped>
.field {
  display: grid;
  gap: var(--space-1);
}
.field__label {
  font-size: var(--text-sm);
  font-weight: var(--weight-medium);
}
.field__input {
  width: 100%;
  padding: 0.7rem 0.9rem;
  background: var(--color-surface);
  border: 1px solid var(--color-line-strong);
  border-radius: var(--radius-sm);
  transition: border-color var(--duration) var(--ease);
}
.field__input:hover {
  border-color: var(--color-ink-subtle);
}
.field__input:focus-visible {
  outline: none;
  border-color: var(--color-focus);
  box-shadow: 0 0 0 3px rgb(47 111 159 / 0.18);
}
.field--invalid .field__input {
  border-color: var(--color-danger);
}
.field__hint,
.field__error {
  font-size: var(--text-xs);
}
.field__hint {
  color: var(--color-ink-subtle);
}
.field__error {
  color: var(--color-danger);
}
</style>
