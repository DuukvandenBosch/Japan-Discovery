<script setup lang="ts">
import { MapPin } from 'lucide-vue-next'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
</script>

<template>
  <EmptyState
    :icon="MapPin"
    title="This page doesn't exist"
    description="The link may be broken, or the page was moved."
  >
    <BaseButton :to="{ name: 'discover' }">Back to Discover</BaseButton>
  </EmptyState>
</template>
