<script setup lang="ts">
import { Bookmark } from 'lucide-vue-next'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
</script>

<template>
  <PageHeader
    eyebrow="Private to you"
    title="Bucket list"
    description="Everything you want to see, taste and do, in one place."
  />
  <EmptyState
    :icon="Bookmark"
    title="Your bucket list is empty"
    description="Places you save from Discover will appear here, ready to tag, prioritise, plan and tick off."
  >
    <BaseButton :to="{ name: 'discover' }">Discover places</BaseButton>
  </EmptyState>
</template>
