<script setup lang="ts">
import type { ItemStatus } from '@/api/types'
import { STATUS_LABELS } from '@/lib/format'

defineProps<{ status: ItemStatus }>()
</script>

<template>
  <span class="status" :class="`status--${status.toLowerCase()}`">{{ STATUS_LABELS[status] }}</span>
</template>

<style scoped>
.status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px 3px 8px;
  border-radius: var(--radius-pill);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  white-space: nowrap;
  background: var(--color-surface);
  box-shadow: inset 0 0 0 1.5px currentColor;
}
.status::before {
  content: '';
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: currentColor;
}
.status--want {
  color: var(--status-want);
}
.status--planned {
  color: var(--status-planned);
}
.status--visited {
  color: var(--status-visited);
}
</style>
