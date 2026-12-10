<script setup lang="ts">
import { Users } from 'lucide-vue-next'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
</script>

<template>
  <PageHeader
    title="Community"
    description="Recommendations, collections and reviews that travellers chose to share."
  />
  <EmptyState
    :icon="Users"
    badge="Coming soon"
    title="Nothing shared yet"
    description="Public collections, reviews and suggested places from other travellers will show up here."
  />
</template>
