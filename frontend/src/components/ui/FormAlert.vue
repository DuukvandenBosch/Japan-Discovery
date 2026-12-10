<script setup lang="ts">
defineProps<{ message: string }>()
</script>

<template>
  <p class="alert" role="alert">{{ message }}</p>
</template>

<style scoped>
.alert {
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-sm);
  background: var(--color-danger-soft);
  color: var(--color-danger);
  font-size: var(--text-sm);
}
</style>
