<script setup lang="ts">
import { Luggage } from 'lucide-vue-next'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
</script>

<template>
  <PageHeader title="Trips" description="Turn your bucket list into a plan: as loose or as detailed as you like." />
  <EmptyState
    :icon="Luggage"
    badge="Coming soon"
    title="No trips planned"
    description="Create a trip, pull in places from your bucket list, arrange them by day, plan with friends and keep an eye on the budget."
  />
</template>
