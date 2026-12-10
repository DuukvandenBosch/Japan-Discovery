<script setup lang="ts">
import { computed, ref } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRouter } from 'vue-router'
import { Luggage, Plus } from 'lucide-vue-next'
import { tripsApi } from '@/api/endpoints'
import type { TripSummary } from '@/api/types'
import TripCard from '@/components/trip/TripCard.vue'
import TripEditor from '@/components/trip/TripEditor.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
import SkeletonGrid from '@/components/ui/SkeletonGrid.vue'
import { daysUntil } from '@/lib/format'

const router = useRouter()
const client = useQueryClient()
const editorOpen = ref(false)

const { data: trips, isPending } = useQuery({ queryKey: ['trips'], queryFn: tripsApi.list })

const upcoming = computed(() =>
  (trips.value ?? []).filter((t) => daysUntil(t.endDate) >= 0).sort((a, b) => a.startDate.localeCompare(b.startDate))
)
const past = computed(() =>
  (trips.value ?? []).filter((t) => daysUntil(t.endDate) < 0).sort((a, b) => b.startDate.localeCompare(a.startDate))
)

async function onCreated(trip: TripSummary) {
  await client.invalidateQueries({ queryKey: ['trips'] })
  await router.push({ name: 'trip', params: { id: trip.id } })
}
</script>

<template>
  <div>
    <PageHeader
      eyebrow="Plan"
      title="Trips"
      description="Turn your bucket list into day-by-day plans, track the budget and plan together."
    >
      <template #actions>
        <BaseButton @click="editorOpen = true"><Plus :size="16" aria-hidden="true" /> New trip</BaseButton>
      </template>
    </PageHeader>

    <SkeletonGrid v-if="isPending" :count="3" />
    <EmptyState
      v-else-if="!trips?.length"
      :icon="Luggage"
      title="No trips planned yet"
      description="Create a trip, add places from your bucket list to each day, and invite your travel buddies to plan with you."
    >
      <BaseButton @click="editorOpen = true">Plan your first trip</BaseButton>
    </EmptyState>
    <template v-else>
      <section v-if="upcoming.length" class="group">
        <h2 class="section-title">Coming up</h2>
        <div class="card-grid">
          <TripCard v-for="trip in upcoming" :key="trip.id" :trip="trip" />
        </div>
      </section>
      <section v-if="past.length" class="group">
        <h2 class="section-title">Past trips</h2>
        <div class="card-grid">
          <TripCard v-for="trip in past" :key="trip.id" :trip="trip" />
        </div>
      </section>
    </template>

    <TripEditor v-model:open="editorOpen" @created="onCreated" />
  </div>
</template>

<style scoped>
.group + .group {
  margin-top: var(--space-7);
}
</style>
