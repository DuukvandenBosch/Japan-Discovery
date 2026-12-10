<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, CalendarDays, Luggage, MapPin, Pencil, Trash2 } from 'lucide-vue-next'
import { tripsApi } from '@/api/endpoints'
import type { TripDetail } from '@/api/types'
import MapCanvas from '@/components/map/MapCanvas.vue'
import BudgetPanel from '@/components/trip/BudgetPanel.vue'
import ItineraryBoard from '@/components/trip/ItineraryBoard.vue'
import MembersPanel from '@/components/trip/MembersPanel.vue'
import TripEditor from '@/components/trip/TripEditor.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import SelectField from '@/components/ui/SelectField.vue'
import UserAvatar from '@/components/ui/UserAvatar.vue'
import { useToast } from '@/composables/useToast'
import { daysUntil, formatDateRange, formatDayHeading, formatMoney } from '@/lib/format'
import { setPageTitle } from '@/router'

type Tab = 'plan' | 'map' | 'budget' | 'people'
const TABS: readonly Tab[] = ['plan', 'map', 'budget', 'people']

const route = useRoute()
const router = useRouter()
const client = useQueryClient()
const toast = useToast()

const id = computed(() => String(route.params.id))
const key = computed(() => ['trip', id.value])

const { data, isPending, isError } = useQuery({ queryKey: key, queryFn: () => tripsApi.get(id.value) })
watch(data, (d) => d && setPageTitle(d.trip.name))

const tab = computed({
  get: (): Tab => TABS.find((t) => t === route.query.tab) ?? 'plan',
  set: (value: Tab) => void router.replace({ query: { ...route.query, tab: value === 'plan' ? undefined : value } })
})

const editorOpen = ref(false)
const mapDay = ref(0)

function apply(detail: TripDetail) {
  client.setQueryData(key.value, detail)
  void client.invalidateQueries({ queryKey: ['trips'] })
  void client.invalidateQueries({ queryKey: ['bucket'] })
}

const countdown = computed(() => {
  if (!data.value) return ''
  const start = daysUntil(data.value.trip.startDate)
  const end = daysUntil(data.value.trip.endDate)
  if (start > 0) return `${start} ${start === 1 ? 'day' : 'days'} to go`
  if (end >= 0) return `Day ${1 - start} of ${data.value.trip.dayCount}`
  return 'Past trip'
})

const dayOptions = computed(() => [
  { value: 0, label: 'All days' },
  ...Array.from({ length: data.value?.trip.dayCount ?? 0 }, (_, i) => ({
    value: i + 1,
    label: `Day ${i + 1} · ${formatDayHeading(data.value!.trip.startDate, i + 1)}`
  }))
])

const markers = computed(() =>
  (data.value?.itinerary ?? [])
    .filter((e) => e.place && (mapDay.value === 0 || e.dayNumber === mapDay.value))
    .sort((a, b) => (a.dayNumber ?? 999) - (b.dayNumber ?? 999) || a.position - b.position)
    .map((e) => ({
      id: e.id,
      lat: e.place!.lat,
      lng: e.place!.lng,
      title: e.title,
      categoryId: e.place!.categoryId,
      label: e.dayNumber ? String(e.dayNumber) : '·'
    }))
)

async function removeTrip() {
  if (!data.value || !window.confirm(`Delete “${data.value.trip.name}” for everyone? This cannot be undone.`)) return
  try {
    await tripsApi.remove(data.value.trip.id)
    await client.invalidateQueries({ queryKey: ['trips'] })
    toast.success('Trip deleted')
    await router.push({ name: 'trips' })
  } catch (e) {
    toast.error(e)
  }
}

async function onLeft() {
  await client.invalidateQueries({ queryKey: ['trips'] })
  toast.success('You left the trip')
  await router.push({ name: 'trips' })
}
</script>

<template>
  <div v-if="isPending" class="loading" aria-busy="true">Loading trip…</div>
  <EmptyState
    v-else-if="isError || !data"
    :icon="Luggage"
    title="Trip not found"
    description="It may have been deleted, or you're no longer a member."
  >
    <BaseButton :to="{ name: 'trips' }">Back to trips</BaseButton>
  </EmptyState>
  <div v-else>
    <RouterLink :to="{ name: 'trips' }" class="back"><ArrowLeft :size="18" aria-hidden="true" /> Trips</RouterLink>
    <header class="head">
      <div class="head__sun" aria-hidden="true" />
      <p class="head__countdown">{{ countdown }}</p>
      <h1>{{ data.trip.name }}</h1>
      <p class="head__meta">
        <span v-if="data.trip.destination"><MapPin :size="16" aria-hidden="true" /> {{ data.trip.destination }}</span>
        <span
          ><CalendarDays :size="16" aria-hidden="true" />
          {{ formatDateRange(data.trip.startDate, data.trip.endDate) }}</span
        >
        <span v-if="data.trip.budget != null">Budget {{ formatMoney(data.trip.budget, data.trip.currency) }}</span>
      </p>
      <div class="head__foot">
        <span class="head__avatars">
          <UserAvatar
            v-for="m in data.members"
            :key="m.handle"
            :name="m.displayName"
            :size="32"
            :title="m.displayName"
          />
        </span>
        <span class="head__actions">
          <BaseButton size="sm" variant="secondary" @click="editorOpen = true"
            ><Pencil :size="15" aria-hidden="true" /> Edit</BaseButton
          >
          <BaseButton v-if="data.trip.role === 'OWNER'" size="sm" variant="danger" @click="removeTrip">
            <Trash2 :size="15" aria-hidden="true" /> Delete
          </BaseButton>
        </span>
      </div>
    </header>

    <SegmentedControl
      v-model="tab"
      label="Trip sections"
      class="tabs"
      :options="[
        { value: 'plan', label: 'Itinerary', count: data.itinerary.length },
        { value: 'map', label: 'Map' },
        { value: 'budget', label: 'Budget' },
        { value: 'people', label: 'People', count: data.members.length }
      ]"
    />

    <template v-if="tab === 'plan'">
      <p v-if="data.notes" class="notes">{{ data.notes }}</p>
      <ItineraryBoard :detail="data" @update="apply" />
    </template>
    <section v-else-if="tab === 'map'" class="map">
      <SelectField v-model="mapDay" label="Show" hide-label :options="dayOptions" class="map__day" />
      <MapCanvas v-if="markers.length" :markers="markers" :route="mapDay !== 0" height="min(65vh, 600px)" />
      <EmptyState
        v-else
        compact
        :icon="MapPin"
        title="Nothing to show on the map"
        description="Plans with a place appear here, numbered by day."
      />
    </section>
    <BudgetPanel v-else-if="tab === 'budget'" :detail="data" @update="apply" />
    <MembersPanel v-else :detail="data" @update="apply" @left="onLeft" />

    <TripEditor v-model:open="editorOpen" :detail="data" @updated="apply" />
  </div>
</template>

<style scoped>
.loading {
  padding: var(--space-8);
  text-align: center;
  color: var(--color-ink-muted);
}
.back {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-bottom: var(--space-4);
  color: var(--color-ink-muted);
  font-weight: var(--weight-bold);
}
.head {
  position: relative;
  display: grid;
  gap: var(--space-3);
  padding: var(--space-6) var(--space-5);
  overflow: hidden;
  border-radius: var(--radius-xl);
  color: #fff;
  background: linear-gradient(180deg, #14b8a6 0%, var(--color-primary) 45%, var(--color-night) 100%);
}
.head > *:not(.head__sun) {
  position: relative;
}
.head__sun {
  position: absolute;
  right: 8%;
  top: 18%;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: var(--color-sun);
  box-shadow: 0 0 80px 20px rgb(255 194 61 / 0.45);
}
.head__countdown {
  justify-self: start;
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  background: var(--color-sun);
  color: var(--color-ink);
  font-size: var(--text-sm);
  font-weight: 800;
}
.head h1 {
  max-width: 760px;
  font-size: clamp(2.2rem, 1.3rem + 3vw, 4rem);
  font-weight: 800;
  letter-spacing: -0.045em;
}
.head__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-5);
  color: rgb(255 255 255 / 0.88);
  font-weight: var(--weight-semibold);
}
.head__meta span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.head__foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: var(--space-2);
}
.head__avatars {
  display: flex;
}
.head__avatars > * + * {
  margin-left: -8px;
}
.head__actions {
  display: flex;
  gap: var(--space-2);
}
.tabs {
  margin: var(--space-5) 0;
}
.notes {
  margin-bottom: var(--space-4);
  padding: var(--space-4);
  border-left: 4px solid var(--color-sun);
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  background: var(--color-sun-soft);
  white-space: pre-line;
}
.map {
  display: grid;
  gap: var(--space-3);
}
.map__day {
  max-width: 320px;
}
</style>
