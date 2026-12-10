<script setup lang="ts">
withDefaults(defineProps<{ count?: number }>(), { count: 6 })
</script>

<template>
  <div class="card-grid" aria-busy="true" aria-label="Loading">
    <div v-for="n in count" :key="n" class="skeleton">
      <div class="skeleton__photo" />
      <div class="skeleton__line" />
      <div class="skeleton__line skeleton__line--short" />
    </div>
  </div>
</template>

<style scoped>
.skeleton {
  display: grid;
  gap: var(--space-3);
  padding-bottom: var(--space-4);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  overflow: hidden;
}
.skeleton__photo,
.skeleton__line {
  background: linear-gradient(90deg, var(--color-surface-2) 30%, #f7f9fc 50%, var(--color-surface-2) 70%);
  background-size: 300% 100%;
  animation: shimmer 1.3s infinite linear;
}
.skeleton__photo {
  aspect-ratio: 4 / 3;
}
.skeleton__line {
  height: 14px;
  margin: 0 var(--space-4);
  border-radius: var(--radius-pill);
}
.skeleton__line--short {
  width: 55%;
}
@keyframes shimmer {
  from {
    background-position: 100% 0;
  }
  to {
    background-position: 0 0;
  }
}
</style>
