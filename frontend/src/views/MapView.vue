<script setup lang="ts">
import { Map as MapIcon } from 'lucide-vue-next'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
</script>

<template>
  <PageHeader title="Map" description="See what's around you, and where everything you've saved really is." />
  <EmptyState
    :icon="MapIcon"
    badge="Coming soon"
    title="The map arrives with place search"
    description="Explore nearby places, and see your bucket list, collections and trip days on one map."
  />
</template>
