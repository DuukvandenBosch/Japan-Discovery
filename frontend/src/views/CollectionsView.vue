<script setup lang="ts">
import { ref } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRouter } from 'vue-router'
import { FolderHeart, Plus } from 'lucide-vue-next'
import { collectionsApi } from '@/api/endpoints'
import type { CollectionSummary } from '@/api/types'
import CollectionCard from '@/components/collection/CollectionCard.vue'
import CollectionEditor from '@/components/collection/CollectionEditor.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
import SkeletonGrid from '@/components/ui/SkeletonGrid.vue'

const router = useRouter()
const client = useQueryClient()
const editorOpen = ref(false)

const { data: collections, isPending } = useQuery({ queryKey: ['collections', 'mine'], queryFn: collectionsApi.mine })

async function onCreated(collection: CollectionSummary) {
  await client.invalidateQueries({ queryKey: ['collections'] })
  await router.push({ name: 'collection', params: { id: collection.id } })
}
</script>

<template>
  <div>
    <PageHeader
      eyebrow="Organise"
      title="Collections"
      description="Themed lists from your bucket list – keep them private, share a link, or publish them."
    >
      <template #actions>
        <BaseButton @click="editorOpen = true"><Plus :size="16" aria-hidden="true" /> New collection</BaseButton>
      </template>
    </PageHeader>

    <SkeletonGrid v-if="isPending" :count="3" />
    <EmptyState
      v-else-if="!collections?.length"
      :icon="FolderHeart"
      title="No collections yet"
      description="Try “Rainy-day ideas”, “Best coffee in Lisbon” or “Kyoto with the kids”."
    >
      <BaseButton @click="editorOpen = true">Create your first collection</BaseButton>
    </EmptyState>
    <div v-else class="card-grid">
      <CollectionCard v-for="c in collections" :key="c.id" :collection="c" />
    </div>

    <CollectionEditor v-model:open="editorOpen" @saved="onCreated" />
  </div>
</template>
