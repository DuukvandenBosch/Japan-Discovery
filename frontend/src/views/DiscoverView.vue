<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useRoute, useRouter } from 'vue-router'
import { LocateFixed, Map as MapIcon, Search, SearchX, Sparkles } from 'lucide-vue-next'
import { placesApi } from '@/api/endpoints'
import type { PlaceSummary } from '@/api/types'
import MapCanvas from '@/components/map/MapCanvas.vue'
import CategoryChips from '@/components/place/CategoryChips.vue'
import PlaceCard from '@/components/place/PlaceCard.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import SkeletonGrid from '@/components/ui/SkeletonGrid.vue'
import { useGeolocation } from '@/composables/useGeolocation'
import { category as categoryInfo } from '@/lib/categories'
import { distanceMeters } from '@/lib/format'

const route = useRoute()
const router = useRouter()
const geo = useGeolocation()

const IDEAS = ['Temples in Kyoto', 'Ramen in Tokyo', 'Hikes near Lisbon', 'Night markets Taipei', 'Museums in Paris']

// The URL is the source of truth, so searches can be shared and the back button works.
const q = computed(() => (typeof route.query.q === 'string' ? route.query.q.trim() : ''))
const cat = computed(() => {
  const n = Number(route.query.cat)
  return Number.isInteger(n) && n >= 1 && n <= 6 ? n : null
})
const near = computed(() => {
  if (typeof route.query.near !== 'string') return null
  const [lat, lng] = route.query.near.split(',').map(Number)
  return lat !== undefined && lng !== undefined && Number.isFinite(lat) && Number.isFinite(lng) ? { lat, lng } : null
})

const draft = ref(q.value)
watch(q, (value) => (draft.value = value))
const view = ref<'grid' | 'map'>('grid')
const selectedId = ref<string | null>(null)

function update(query: Record<string, string | undefined>) {
  const next = { ...route.query, ...query }
  for (const key of Object.keys(next)) if (!next[key]) delete next[key]
  void router.push({ name: 'discover', query: next })
}

const category = computed({
  get: () => cat.value,
  set: (value: number | null) => update({ cat: value ? String(value) : undefined })
})

function submit() {
  update({ q: draft.value.trim() || undefined })
}

async function nearMe() {
  const position = await geo.locate()
  if (position) update({ near: `${position.lat.toFixed(4)},${position.lng.toFixed(4)}` })
}

const mode = computed(() => (q.value ? 'search' : near.value ? 'nearby' : 'popular'))

const { data, isPending, isError, error, refetch } = useQuery({
  queryKey: computed(() => ['places', mode.value, q.value, cat.value, near.value?.lat, near.value?.lng]),
  queryFn: (): Promise<PlaceSummary[]> => {
    const category = cat.value ?? undefined
    if (q.value) return placesApi.search(q.value, { ...(near.value ?? {}), category })
    if (near.value) return placesApi.nearby(near.value.lat, near.value.lng, 3000, category)
    return placesApi.popular(category)
  }
})

const { data: provider } = useQuery({
  queryKey: ['places', 'provider'],
  queryFn: placesApi.provider,
  staleTime: Infinity
})

const places = computed(() => data.value ?? [])
const markers = computed(() =>
  places.value.map((p) => ({ id: p.id, lat: p.lat, lng: p.lng, title: p.name, categoryId: p.categoryId }))
)

const heading = computed(() => {
  const what = cat.value ? categoryInfo(cat.value).label.toLowerCase() : 'places'
  if (mode.value === 'search') return `Results for “${q.value}”`
  if (mode.value === 'nearby') return `${what.charAt(0).toUpperCase() + what.slice(1)} near you`
  return cat.value ? `Popular ${what}` : 'Popular with travellers'
})
</script>

<template>
  <div class="discover">
    <section class="hero">
      <div class="hero__glow" aria-hidden="true" />
      <p class="hero__kicker"><Sparkles :size="16" aria-hidden="true" /> Your next favourite place is out there</p>
      <h1 class="hero__title">Where to <span>next?</span></h1>
      <form class="search" role="search" @submit.prevent="submit">
        <Search :size="22" class="search__icon" aria-hidden="true" />
        <label for="discover-q" class="visually-hidden">Search places</label>
        <input
          id="discover-q"
          v-model="draft"
          class="search__input"
          type="search"
          placeholder="A city, a dish, a temple, a hike…"
          maxlength="200"
          autocomplete="off"
        />
        <BaseButton type="submit" class="search__button">Search</BaseButton>
      </form>
      <div class="hero__row">
        <CategoryChips v-model="category" dark />
      </div>
      <div class="hero__row hero__actions">
        <BaseButton variant="secondary" size="sm" :loading="geo.locating.value" @click="nearMe">
          <LocateFixed :size="16" aria-hidden="true" /> Near me
        </BaseButton>
        <span v-if="!q" class="hero__ideas">
          Try
          <button v-for="idea in IDEAS" :key="idea" type="button" class="idea" @click="update({ q: idea })">
            {{ idea }}
          </button>
        </span>
      </div>
    </section>

    <FormAlert v-if="geo.error.value" :message="geo.error.value" tone="info" class="discover__alert" />

    <section class="results">
      <div class="section-title results__head">
        <h2>{{ heading }}</h2>
        <div class="results__tools">
          <BaseButton v-if="q || near" variant="ghost" size="sm" @click="update({ q: undefined, near: undefined })">
            Clear search
          </BaseButton>
          <SegmentedControl
            v-if="places.length"
            v-model="view"
            label="View"
            :options="[
              { value: 'grid', label: 'Cards' },
              { value: 'map', label: 'Map' }
            ]"
          />
        </div>
      </div>

      <SkeletonGrid v-if="isPending" />
      <EmptyState
        v-else-if="isError"
        :icon="SearchX"
        title="Search isn't available right now"
        :description="error?.message"
      >
        <BaseButton variant="secondary" @click="refetch()">Try again</BaseButton>
      </EmptyState>
      <EmptyState
        v-else-if="!places.length && mode === 'popular'"
        :icon="Sparkles"
        title="Start with a search"
        description="Nothing is trending yet. Search for a city, a dish or an activity – everything you save shows up here for other travellers too."
      />
      <EmptyState
        v-else-if="!places.length"
        :icon="SearchX"
        title="No places found"
        description="Try other words, a different category, or a bigger city."
      />
      <template v-else>
        <div v-if="view === 'map'" class="results__map">
          <MapCanvas
            :markers="markers"
            :selected-id="selectedId"
            :center="near"
            height="min(68vh, 620px)"
            @select="selectedId = $event"
          />
          <div class="results__side">
            <PlaceCard
              v-for="place in places"
              :key="place.id"
              :place="place"
              :highlighted="place.id === selectedId"
              :distance="near ? distanceMeters(near, place) : null"
              @mouseenter="selectedId = place.id"
            />
          </div>
        </div>
        <div v-else class="card-grid">
          <PlaceCard
            v-for="place in places"
            :key="place.id"
            :place="place"
            :distance="near ? distanceMeters(near, place) : null"
          />
        </div>
      </template>
      <p v-if="provider" class="subtle results__credit">
        <MapIcon :size="13" aria-hidden="true" />
        Place data from {{ provider.provider === 'GOOGLE' ? 'Google Maps' : 'OpenStreetMap contributors' }}.
      </p>
    </section>
  </div>
</template>

<style scoped>
.hero {
  position: relative;
  display: grid;
  gap: var(--space-4);
  padding: var(--space-7) var(--space-5) var(--space-6);
  overflow: hidden;
  border-radius: var(--radius-xl);
  color: #fff;
  background:
    radial-gradient(circle at 12% 120%, rgb(14 143 134 / 0.75), transparent 50%),
    linear-gradient(155deg, var(--color-night-2), var(--color-night) 70%);
}
.hero__glow {
  position: absolute;
  top: -70px;
  right: -40px;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: var(--color-sun);
  opacity: 0.95;
  box-shadow: 0 0 120px 40px rgb(255 194 61 / 0.35);
}
.hero > *:not(.hero__glow) {
  position: relative;
}
.hero__kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #5eead4;
  font-weight: var(--weight-bold);
  font-size: var(--text-sm);
}
.hero__title {
  font-size: var(--text-hero);
  font-weight: 800;
  letter-spacing: -0.05em;
  line-height: 0.95;
}
.hero__title span {
  color: var(--color-sun);
}
.search {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  max-width: 720px;
  padding: 6px 6px 6px var(--space-4);
  border-radius: var(--radius-pill);
  background: #fff;
  color: var(--color-ink);
  box-shadow: var(--shadow-lg);
}
.search__icon {
  flex: none;
  color: var(--color-ink-subtle);
}
.search__input {
  flex: 1;
  min-width: 0;
  padding: 0.6rem 0;
  border: 0;
  outline: none;
  background: transparent;
  font-size: var(--text-lg);
  font-weight: var(--weight-semibold);
}
.search__button {
  padding: 0.8rem 1.4rem;
}
.hero__actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
}
.hero__ideas {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  color: rgb(255 255 255 / 0.65);
  font-size: var(--text-sm);
}
.idea {
  padding: 4px 10px;
  border: 0;
  border-radius: var(--radius-pill);
  background: rgb(255 255 255 / 0.1);
  color: #fff;
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
  cursor: pointer;
}
.idea:hover {
  background: rgb(255 255 255 / 0.2);
}
.discover__alert {
  margin-top: var(--space-4);
}
.results {
  margin-top: var(--space-7);
}
.results__head {
  flex-wrap: wrap;
  align-items: center;
}
.results__head h2 {
  font-size: var(--text-2xl);
}
.results__tools {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.results__map {
  display: grid;
  gap: var(--space-4);
}
.results__side {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 240px), 1fr));
  gap: var(--space-4);
}
.results__credit {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: var(--space-6);
}
@media (min-width: 1000px) {
  .hero {
    padding: var(--space-8) var(--space-7) var(--space-7);
  }
  .results__map {
    grid-template-columns: minmax(0, 1.5fr) minmax(300px, 1fr);
    align-items: start;
  }
  .results__map > :first-child {
    position: sticky;
    top: calc(var(--topbar-height) + var(--space-4));
  }
  .results__side {
    grid-template-columns: 1fr;
    max-height: min(68vh, 620px);
    overflow-y: auto;
    padding-right: 4px;
  }
}
</style>
