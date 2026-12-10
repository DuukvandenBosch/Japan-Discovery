<script setup lang="ts">
import { Star } from 'lucide-vue-next'

/** A 1–5 rating. Read-only when `readonly`, otherwise a radio group (null = not rated). */
const model = defineModel<number | null>({ default: null })

withDefaults(defineProps<{ readonly?: boolean; size?: number; label?: string }>(), {
  readonly: false,
  size: 18,
  label: 'Rating'
})
</script>

<template>
  <span v-if="readonly" class="stars" role="img" :aria-label="`${model ?? 0} out of 5`">
    <Star v-for="n in 5" :key="n" :size="size" :class="{ stars__on: n <= Math.round(model ?? 0) }" aria-hidden="true" />
  </span>
  <span v-else class="stars stars--input" role="radiogroup" :aria-label="label">
    <button
      v-for="n in 5"
      :key="n"
      type="button"
      role="radio"
      class="stars__button"
      :aria-checked="model === n"
      :aria-label="`${n} star${n > 1 ? 's' : ''}`"
      @click="model = model === n ? null : n"
    >
      <Star :size="size + 6" :class="{ stars__on: n <= (model ?? 0) }" aria-hidden="true" />
    </button>
  </span>
</template>

<style scoped>
.stars {
  display: inline-flex;
  align-items: center;
  gap: 1px;
  color: var(--color-line-strong);
}
.stars__on {
  color: var(--color-sun);
  fill: var(--color-sun);
}
.stars__button {
  padding: 2px;
  border: 0;
  background: none;
  color: var(--color-line-strong);
  cursor: pointer;
  transition: transform var(--duration) var(--ease);
}
.stars__button:hover {
  transform: scale(1.15);
}
</style>
