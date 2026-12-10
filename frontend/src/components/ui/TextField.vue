<script setup lang="ts">
import { useId } from 'vue'

const model = defineModel<string>({ required: true })

withDefaults(
  defineProps<{
    label: string
    type?: 'text' | 'email' | 'password' | 'search' | 'url' | 'date' | 'time' | 'number'
    autocomplete?: string
    placeholder?: string
    hint?: string
    error?: string
    required?: boolean
    min?: string
    max?: string
    step?: string
    maxlength?: number
    /** Visually hide the label (it stays available to screen readers). */
    hideLabel?: boolean
  }>(),
  {
    type: 'text',
    autocomplete: 'off',
    placeholder: undefined,
    hint: undefined,
    error: undefined,
    required: false,
    min: undefined,
    max: undefined,
    step: undefined,
    maxlength: undefined,
    hideLabel: false
  }
)

const id = useId()
</script>

<template>
  <div class="field" :class="{ 'field--invalid': error }">
    <label :for="id" class="field__label" :class="{ 'visually-hidden': hideLabel }">{{ label }}</label>
    <input
      :id="id"
      v-model="model"
      class="field__input"
      :type="type"
      :autocomplete="autocomplete"
      :placeholder="placeholder"
      :required="required"
      :min="min"
      :max="max"
      :step="step"
      :maxlength="maxlength"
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
  padding: 0.65rem 0.9rem;
  background: var(--color-surface);
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-sm);
  transition:
    border-color var(--duration) var(--ease),
    box-shadow var(--duration) var(--ease);
}
.field__input:hover {
  border-color: var(--color-line-strong);
}
.field__input:focus-visible {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 4px rgb(14 143 134 / 0.15);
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
  font-weight: var(--weight-semibold);
}
</style>
