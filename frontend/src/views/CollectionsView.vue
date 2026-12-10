<script setup lang="ts">
import { FolderHeart } from 'lucide-vue-next'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
</script>

<template>
  <PageHeader title="Collections" description="Group saved places into lists you can keep private or share." />
  <EmptyState
    :icon="FolderHeart"
    badge="Coming soon"
    title="No collections yet"
    description="Build collections like “Tokyo weekend” or “Best ramen” from your bucket list, then share them with a link."
  />
</template>
