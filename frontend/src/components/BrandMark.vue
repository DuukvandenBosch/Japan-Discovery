<script setup lang="ts">
withDefaults(defineProps<{ light?: boolean }>(), { light: false })
</script>

<template>
  <RouterLink :to="{ name: 'discover' }" class="brand" :class="{ 'brand--light': light }">
    <span class="brand__mark" aria-hidden="true">
      <svg viewBox="0 0 32 32" width="30" height="30">
        <rect width="32" height="32" rx="10" fill="#0e8f86" />
        <circle cx="22.5" cy="9.5" r="4" fill="#ffc23d" />
        <path d="M5 24 12.5 13l5 7 3-4L27 24Z" fill="#fff" />
      </svg>
    </span>
    <span class="brand__word">wanderlist</span>
  </RouterLink>
</template>

<style scoped>
.brand {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  font-family: var(--font-display);
  font-size: 1.4rem;
  font-weight: 800;
  letter-spacing: -0.045em;
  color: var(--color-ink);
}
.brand--light {
  color: #fff;
}
.brand__mark svg {
  transition: transform 300ms var(--ease);
}
.brand:hover .brand__mark svg {
  transform: rotate(-8deg) scale(1.05);
}
</style>
