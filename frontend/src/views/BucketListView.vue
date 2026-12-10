<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoute, useRouter } from 'vue-router'
import { Bookmark, Compass, Plus, Search } from 'lucide-vue-next'
import { bucketApi, type BucketFilter } from '@/api/endpoints'
import type { BucketItem, ItemStatus } from '@/api/types'
import BucketItemCard from '@/components/bucket/BucketItemCard.vue'
import ItemEditor from '@/components/bucket/ItemEditor.vue'
import MapCanvas from '@/components/map/MapCanvas.vue'
import CategoryChips from '@/components/place/CategoryChips.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import SelectField from '@/components/ui/SelectField.vue'
import SkeletonGrid from '@/components/ui/SkeletonGrid.vue'
import { useToast } from '@/composables/useToast'
import { refreshPersonalData } from '@/lib/queries'

const route = useRoute()
const router = useRouter()
const client = useQueryClient()
const toast = useToast()

const STATUSES = ['WANT', 'PLANNED', 'VISITED'] as const

const filter = computed<BucketFilter>(() => {
  const { status, cat, tag, q, sort } = route.query
  return {
    status: STATUSES.find((s) => s === status),
    category: Number(cat) >= 1 && Number(cat) <= 6 ? Number(cat) : undefined,
    tag: typeof tag === 'string' && tag ? tag : undefined,
    q: typeof q === 'string' && q ? q : undefined,
    sort: sort === 'priority' || sort === 'title' ? sort : 'recent'
  }
})

function update(patch: Record<string, string | undefined>) {
  const next: Record<string, string> = {}
  for (const [key, value] of Object.entries({ ...route.query, ...patch })) {
    if (typeof value === 'string' && value) next[key] = value
  }
  void router.replace({ name: 'bucket-list', query: next })
}

const status = computed({
  get: (): ItemStatus | 'ALL' => filter.value.status ?? 'ALL',
  set: (value: ItemStatus | 'ALL') => update({ status: value === 'ALL' ? undefined : value })
})
const category = computed({
  get: () => filter.value.category ?? null,
  set: (value: number | null) => update({ cat: value ? String(value) : undefined })
})
const tag = computed({
  get: () => filter.value.tag ?? '',
  set: (value: string) => update({ tag: value || undefined })
})
const sort = computed({
  get: () => filter.value.sort ?? 'recent',
  set: (value: string) => update({ sort: value === 'recent' ? undefined : value })
})

// Debounced free-text search.
const search = ref(filter.value.q ?? '')
let timer: ReturnType<typeof setTimeout> | undefined
watch(search, (value) => {
  clearTimeout(timer)
  timer = setTimeout(() => {
    if ((value.trim() || undefined) !== filter.value.q) update({ q: value.trim() || undefined })
  }, 300)
})
watch(
  () => filter.value.q,
  (value) => {
    if ((value ?? '') !== search.value.trim()) search.value = value ?? ''
  }
)

const view = ref<'grid' | 'map'>('grid')
const selectedId = ref<string | null>(null)
const editorOpen = ref(false)

const { data: items, isPending } = useQuery({
  queryKey: computed(() => ['bucket', 'list', filter.value]),
  queryFn: () => bucketApi.list(filter.value)
})
const { data: stats } = useQuery({ queryKey: ['bucket', 'stats'], queryFn: bucketApi.stats })
const { data: tags } = useQuery({ queryKey: ['bucket', 'tags'], queryFn: bucketApi.tags })

const statusOptions = computed(() => [
  { value: 'ALL' as const, label: 'All', count: stats.value?.total },
  { value: 'WANT' as const, label: 'Want to go', count: stats.value?.want },
  { value: 'PLANNED' as const, label: 'Planned', count: stats.value?.planned },
  { value: 'VISITED' as const, label: 'Been there', count: stats.value?.visited }
])
const tagOptions = computed(() => [
  { value: '', label: 'All tags' },
  ...(tags.value ?? []).map((t) => ({ value: t.name, label: `#${t.name} (${t.count})` }))
])
const sortOptions = [
  { value: 'recent', label: 'Recently added' },
  { value: 'priority', label: 'Priority' },
  { value: 'title', label: 'A–Z' }
]

const filtered = computed(() => !!(filter.value.status || filter.value.category || filter.value.tag || filter.value.q))
const progress = computed(() =>
  stats.value && stats.value.total ? Math.round((stats.value.visited / stats.value.total) * 100) : 0
)
const markers = computed(() =>
  (items.value ?? [])
    .filter((i): i is BucketItem & { place: NonNullable<BucketItem['place']> } => i.place !== null)
    .map((i) => ({
      id: i.id,
      lat: i.place.lat,
      lng: i.place.lng,
      title: i.title,
      categoryId: i.categoryId,
      muted: i.status === 'VISITED'
    }))
)

async function onCreated(item: BucketItem) {
  toast.success(`Added “${item.title}”`)
  await refreshPersonalData(client)
}
</script>

<template>
  <div>
    <PageHeader
      eyebrow="Private to you"
      title="Your bucket list"
      description="Everything you want to do, in one place."
    >
      <template #actions>
        <BaseButton variant="secondary" :to="{ name: 'discover' }"
          ><Compass :size="16" aria-hidden="true" /> Find places</BaseButton
        >
        <BaseButton @click="editorOpen = true"><Plus :size="16" aria-hidden="true" /> Add your own</BaseButton>
      </template>
    </PageHeader>

    <section v-if="stats && stats.total" class="progress" aria-label="Progress">
      <div class="progress__numbers">
        <strong>{{ stats.visited }}</strong> of {{ stats.total }} done
        <span class="subtle">· {{ stats.planned }} planned</span>
      </div>
      <div class="progress__bar" role="progressbar" :aria-valuenow="progress" aria-valuemin="0" aria-valuemax="100">
        <span :style="{ width: `${progress}%` }" />
      </div>
    </section>

    <div class="filters">
      <SegmentedControl v-model="status" label="Status" :options="statusOptions" />
      <div class="filters__row">
        <label class="search">
          <Search :size="18" aria-hidden="true" />
          <span class="visually-hidden">Search your list</span>
          <input v-model="search" type="search" placeholder="Search your list" maxlength="100" />
        </label>
        <SelectField v-if="tags?.length" v-model="tag" label="Tag" hide-label :options="tagOptions" />
        <SelectField v-model="sort" label="Sort" hide-label :options="sortOptions" />
        <SegmentedControl
          v-model="view"
          label="View"
          :options="[
            { value: 'grid', label: 'Cards' },
            { value: 'map', label: 'Map' }
          ]"
        />
      </div>
      <CategoryChips v-model="category" all-label="All categories" />
    </div>

    <SkeletonGrid v-if="isPending" />
    <EmptyState
      v-else-if="!items?.length && !filtered"
      :icon="Bookmark"
      title="Your bucket list is empty"
      description="Search for places on Discover and save the ones you'd love to visit, or add your own ideas."
    >
      <BaseButton :to="{ name: 'discover' }">Discover places</BaseButton>
      <BaseButton variant="secondary" @click="editorOpen = true">Add your own</BaseButton>
    </EmptyState>
    <EmptyState
      v-else-if="!items?.length"
      compact
      :icon="Search"
      title="Nothing matches these filters"
      description="Try another status, category or tag."
    >
      <BaseButton variant="secondary" @click="router.replace({ name: 'bucket-list' })">Clear filters</BaseButton>
    </EmptyState>
    <div v-else-if="view === 'map'" class="map-view">
      <MapCanvas
        :markers="markers"
        :selected-id="selectedId"
        height="min(65vh, 600px)"
        @select="router.push({ name: 'bucket-item', params: { id: $event } })"
      />
      <p v-if="markers.length < items.length" class="subtle">
        {{ items.length - markers.length }} item(s) without a place aren't shown on the map.
      </p>
    </div>
    <div v-else class="card-grid">
      <BucketItemCard v-for="item in items" :key="item.id" :item="item" />
    </div>

    <ItemEditor v-model:open="editorOpen" @saved="onCreated" />
  </div>
</template>

<style scoped>
.progress {
  display: grid;
  gap: var(--space-2);
  margin-bottom: var(--space-5);
  padding: var(--space-4) var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-night);
  color: #fff;
}
.progress__numbers strong {
  font-family: var(--font-display);
  font-size: var(--text-2xl);
  color: var(--color-sun);
}
.progress__numbers .subtle {
  color: rgb(255 255 255 / 0.6);
}
.progress__bar {
  height: 10px;
  border-radius: var(--radius-pill);
  background: rgb(255 255 255 / 0.12);
  overflow: hidden;
}
.progress__bar span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #5eead4, var(--color-sun));
  transition: width 600ms var(--ease);
}
.filters {
  display: grid;
  gap: var(--space-3);
  margin-bottom: var(--space-5);
}
.filters__row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}
.search {
  flex: 1 1 220px;
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-height: 46px;
  padding: 0 var(--space-4);
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  color: var(--color-ink-subtle);
}
.search:focus-within {
  border-color: var(--color-primary);
}
.search input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: none;
  background: transparent;
  color: var(--color-ink);
}
.map-view {
  display: grid;
  gap: var(--space-2);
}
</style>
