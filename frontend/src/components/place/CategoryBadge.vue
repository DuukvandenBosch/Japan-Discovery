<script setup lang="ts">
import { computed } from 'vue'
import { category } from '@/lib/categories'

const props = withDefaults(defineProps<{ categoryId: number | null | undefined; solid?: boolean }>(), {
  solid: false
})
const info = computed(() => category(props.categoryId))
</script>

<template>
  <span class="badge" :class="{ 'badge--solid': solid }" :style="{ '--tint': info.color }">
    <component :is="info.icon" :size="13" :stroke-width="2.25" aria-hidden="true" />
    {{ info.label }}
  </span>
</template>

<style scoped>
.badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 9px;
  border-radius: var(--radius-pill);
  background: color-mix(in srgb, var(--tint) 12%, white);
  color: var(--tint);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  white-space: nowrap;
}
.badge--solid {
  background: var(--tint);
  color: #fff;
}
</style>
