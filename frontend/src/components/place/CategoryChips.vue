<script setup lang="ts">
import { Sparkles } from 'lucide-vue-next'
import { CATEGORIES } from '@/lib/categories'

/** null = all categories. */
const model = defineModel<number | null>({ required: true })

withDefaults(defineProps<{ allLabel?: string; dark?: boolean }>(), { allLabel: 'Everything', dark: false })
</script>

<template>
  <div class="chips" :class="{ 'chips--dark': dark }" role="radiogroup" aria-label="Category">
    <button type="button" role="radio" class="chip" :aria-checked="model === null" @click="model = null">
      <Sparkles :size="15" aria-hidden="true" />
      {{ allLabel }}
    </button>
    <button
      v-for="c in CATEGORIES"
      :key="c.id"
      type="button"
      role="radio"
      class="chip"
      :style="{ '--tint': c.color }"
      :aria-checked="model === c.id"
      @click="model = model === c.id ? null : c.id"
    >
      <component :is="c.icon" :size="15" aria-hidden="true" />
      {{ c.label }}
    </button>
  </div>
</template>

<style scoped>
.chips {
  display: flex;
  gap: var(--space-2);
  overflow-x: auto;
  padding: 2px;
  scrollbar-width: none;
}
.chips::-webkit-scrollbar {
  display: none;
}
.chip {
  --tint: var(--color-ink);
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0.5rem 0.95rem;
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  color: var(--color-ink);
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
  cursor: pointer;
  transition: all var(--duration) var(--ease);
}
.chip svg {
  color: var(--tint);
}
.chip:hover {
  border-color: var(--tint);
}
.chip[aria-checked='true'] {
  border-color: var(--tint);
  background: var(--tint);
  color: #fff;
}
.chip[aria-checked='true'] svg {
  color: #fff;
}
.chips--dark .chip {
  background: rgb(255 255 255 / 0.08);
  border-color: rgb(255 255 255 / 0.16);
  color: #fff;
}
.chips--dark .chip svg {
  color: #fff;
}
.chips--dark .chip[aria-checked='true'] {
  background: var(--color-sun);
  border-color: var(--color-sun);
  color: var(--color-ink);
}
.chips--dark .chip[aria-checked='true'] svg {
  color: var(--color-ink);
}
</style>
