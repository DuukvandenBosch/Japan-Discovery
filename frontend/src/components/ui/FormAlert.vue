<script setup lang="ts">
withDefaults(defineProps<{ message: string; tone?: 'error' | 'info' }>(), { tone: 'error' })
</script>

<template>
  <p class="alert" :class="`alert--${tone}`" :role="tone === 'error' ? 'alert' : 'status'">{{ message }}</p>
</template>

<style scoped>
.alert {
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-sm);
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
.alert--error {
  background: var(--color-danger-soft);
  color: var(--color-danger);
}
.alert--info {
  background: var(--color-sun-soft);
  color: #7a4d00;
}
</style>
