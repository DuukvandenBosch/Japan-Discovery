<script setup lang="ts">
import { useId } from 'vue'

const model = defineModel<string>({ required: true })

withDefaults(
  defineProps<{
    label: string
    placeholder?: string
    hint?: string
    error?: string
    rows?: number
    maxlength?: number
  }>(),
  { placeholder: undefined, hint: undefined, error: undefined, rows: 4, maxlength: undefined }
)

const id = useId()
</script>

<template>
  <div class="field" :class="{ 'field--invalid': error }">
    <label :for="id" class="field__label">{{ label }}</label>
    <textarea
      :id="id"
      v-model="model"
      class="field__input"
      :rows="rows"
      :placeholder="placeholder"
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
}
.field__label {
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
.field__input {
  width: 100%;
  padding: 0.7rem 0.9rem;
  background: var(--color-surface);
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-sm);
  resize: vertical;
  line-height: 1.5;
}
.field__input:focus-visible {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 4px rgb(14 143 134 / 0.15);
}
.field--invalid .field__input {
  border-color: var(--color-danger);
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
