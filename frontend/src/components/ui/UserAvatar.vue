<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{ name: string; size?: number }>(), { size: 36 })

const PALETTE = ['#0e8f86', '#7c3aed', '#ea580c', '#0284c7', '#db2777', '#16a34a']

const initial = computed(() => props.name.trim().charAt(0).toUpperCase() || '?')
const color = computed(() => {
  let hash = 0
  for (const char of props.name) hash = (hash * 31 + char.charCodeAt(0)) | 0
  return PALETTE[Math.abs(hash) % PALETTE.length]
})
</script>

<template>
  <span
    class="avatar"
    :style="{ width: `${size}px`, height: `${size}px`, background: color, fontSize: `${size * 0.42}px` }"
    aria-hidden="true"
    >{{ initial }}</span
  >
</template>

<style scoped>
.avatar {
  display: inline-grid;
  place-items: center;
  flex: none;
  border-radius: 50%;
  color: #fff;
  font-family: var(--font-display);
  font-weight: 800;
  box-shadow: 0 0 0 2px var(--color-surface);
}
</style>
