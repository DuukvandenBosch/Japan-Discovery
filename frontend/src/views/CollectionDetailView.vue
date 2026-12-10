<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, ArrowUp, FolderHeart, Link2, Pencil, Plus, Trash2, X } from 'lucide-vue-next'
import { bucketApi, collectionsApi } from '@/api/endpoints'
import type { CollectionEntry, CollectionSummary } from '@/api/types'
import CollectionEditor from '@/components/collection/CollectionEditor.vue'
import MapCanvas from '@/components/map/MapCanvas.vue'
import CategoryBadge from '@/components/place/CategoryBadge.vue'
import PlaceCard from '@/components/place/PlaceCard.vue'
import PlacePhoto from '@/components/place/PlacePhoto.vue'
import StatusBadge from '@/components/place/StatusBadge.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import UserAvatar from '@/components/ui/UserAvatar.vue'
import { useToast } from '@/composables/useToast'
import { relativeTime, VISIBILITY_LABELS } from '@/lib/format'
import { refreshPersonalData } from '@/lib/queries'
import { setPageTitle } from '@/router'

const route = useRoute()
const router = useRouter()
const client = useQueryClient()
const toast = useToast()

const id = computed(() => String(route.params.id))
const key = computed(() => ['collection', id.value])

const { data, isPending, isError } = useQuery({ queryKey: key, queryFn: () => collectionsApi.get(id.value) })
watch(data, (d) => d && setPageTitle(d.collection.name))

const view = ref<'list' | 'map'>('list')
const editorOpen = ref(false)
const pickerOpen = ref(false)
const pickerQuery = ref('')

const { data: myItems } = useQuery({
  queryKey: ['bucket', 'list', {}],
  queryFn: () => bucketApi.list(),
  enabled: computed(() => pickerOpen.value && !!data.value?.mine)
})

const entries = computed(() => data.value?.entries ?? [])
const candidates = computed(() => {
  const inside = new Set(entries.value.map((e) => e.itemId))
  const q = pickerQuery.value.trim().toLowerCase()
  return (myItems.value ?? []).filter((i) => !inside.has(i.id) && (!q || i.title.toLowerCase().includes(q)))
})
const markers = computed(() =>
  entries.value.flatMap((e, index) =>
    e.place
      ? [
          {
            id: e.itemId,
            lat: e.place.lat,
            lng: e.place.lng,
            title: e.title,
            categoryId: e.categoryId,
            label: String(index + 1)
          }
        ]
      : []
  )
)

async function refresh() {
  await client.invalidateQueries({ queryKey: key.value })
  await refreshPersonalData(client)
}

async function add(itemId: string) {
  try {
    await collectionsApi.addItem(id.value, itemId)
    await refresh()
  } catch (e) {
    toast.error(e)
  }
}

async function remove(entry: CollectionEntry) {
  try {
    await collectionsApi.removeItem(id.value, entry.itemId)
    await refresh()
  } catch (e) {
    toast.error(e)
  }
}

async function move(index: number, delta: number) {
  const ids = entries.value.map((e) => e.itemId)
  const target = index + delta
  if (target < 0 || target >= ids.length) return
  ;[ids[index], ids[target]] = [ids[target]!, ids[index]!]
  // Optimistic: reorder locally, then save.
  if (data.value) {
    const byId = new Map(entries.value.map((e) => [e.itemId, e]))
    client.setQueryData(key.value, { ...data.value, entries: ids.map((i) => byId.get(i)!) })
  }
  try {
    await collectionsApi.reorder(id.value, ids)
  } catch (e) {
    toast.error(e)
    await client.invalidateQueries({ queryKey: key.value })
  }
}

async function share() {
  const collection = data.value?.collection
  if (!collection) return
  if (collection.visibility === 'PRIVATE') {
    toast.info('This collection is private. Edit it and choose “Anyone with the link” or “Public” to share it.')
    return
  }
  const url = `${window.location.origin}/collections/${collection.id}`
  try {
    await navigator.clipboard.writeText(url)
    toast.success('Link copied')
  } catch {
    window.prompt('Copy this link', url)
  }
}

async function removeCollection() {
  if (!window.confirm('Delete this collection? The places stay on your bucket list.')) return
  try {
    await collectionsApi.remove(id.value)
    await client.invalidateQueries({ queryKey: ['collections'] })
    toast.success('Collection deleted')
    await router.push({ name: 'collections' })
  } catch (e) {
    toast.error(e)
  }
}

async function onEdited(updated: CollectionSummary) {
  toast.success(`Saved “${updated.name}”`)
  await refresh()
}
</script>

<template>
  <div v-if="isPending" class="loading" aria-busy="true">Loading collection…</div>
  <EmptyState
    v-else-if="isError || !data"
    :icon="FolderHeart"
    title="Collection not found"
    description="It may be private, or it was deleted."
  >
    <BaseButton :to="{ name: 'community' }">Browse public collections</BaseButton>
  </EmptyState>
  <div v-else>
    <header class="head">
      <div class="head__text">
        <p class="head__kicker">
          {{ VISIBILITY_LABELS[data.collection.visibility].label }} collection · updated
          {{ relativeTime(data.collection.updatedAt) }}
        </p>
        <h1>{{ data.collection.name }}</h1>
        <p v-if="data.collection.description" class="head__description">{{ data.collection.description }}</p>
        <RouterLink :to="{ name: 'user', params: { handle: data.collection.owner.handle } }" class="head__owner">
          <UserAvatar :name="data.collection.owner.displayName" :size="28" />
          {{ data.collection.owner.displayName }}
        </RouterLink>
        <div class="head__actions">
          <template v-if="data.mine">
            <BaseButton size="sm" @click="pickerOpen = true"
              ><Plus :size="15" aria-hidden="true" /> Add places</BaseButton
            >
            <BaseButton size="sm" variant="secondary" @click="share"
              ><Link2 :size="15" aria-hidden="true" /> Share</BaseButton
            >
            <BaseButton size="sm" variant="secondary" @click="editorOpen = true">
              <Pencil :size="15" aria-hidden="true" /> Edit
            </BaseButton>
            <BaseButton size="sm" variant="danger" @click="removeCollection">
              <Trash2 :size="15" aria-hidden="true" /> Delete
            </BaseButton>
          </template>
          <BaseButton v-else size="sm" variant="secondary" @click="share">
            <Link2 :size="15" aria-hidden="true" /> Copy link
          </BaseButton>
        </div>
      </div>
    </header>

    <div class="section-title toolbar">
      <h2>{{ entries.length }} {{ entries.length === 1 ? 'place' : 'places' }}</h2>
      <SegmentedControl
        v-if="markers.length"
        v-model="view"
        label="View"
        :options="[
          { value: 'list', label: 'List' },
          { value: 'map', label: 'Map' }
        ]"
      />
    </div>

    <EmptyState
      v-if="!entries.length"
      compact
      :icon="FolderHeart"
      title="Nothing in here yet"
      :description="data.mine ? 'Add places from your bucket list.' : 'The owner hasn’t added any places yet.'"
    >
      <BaseButton v-if="data.mine" @click="pickerOpen = true">Add places</BaseButton>
    </EmptyState>
    <MapCanvas v-else-if="view === 'map'" :markers="markers" height="min(65vh, 560px)" />
    <ol v-else-if="data.mine" class="entries">
      <li v-for="(entry, index) in entries" :key="entry.itemId" class="entry">
        <span class="entry__number">{{ index + 1 }}</span>
        <PlacePhoto :src="entry.place?.photoUrl" :category-id="entry.categoryId" ratio="1 / 1" class="entry__photo" />
        <div class="entry__text">
          <RouterLink :to="{ name: 'bucket-item', params: { id: entry.itemId } }" class="entry__title">{{
            entry.title
          }}</RouterLink>
          <span class="entry__meta">
            <CategoryBadge :category-id="entry.categoryId" />
            <StatusBadge v-if="entry.status" :status="entry.status" />
          </span>
        </div>
        <div class="entry__actions">
          <BaseButton variant="ghost" size="sm" icon :disabled="index === 0" @click="move(index, -1)">
            <ArrowUp :size="16" aria-hidden="true" /><span class="visually-hidden">Move up</span>
          </BaseButton>
          <BaseButton variant="ghost" size="sm" icon :disabled="index === entries.length - 1" @click="move(index, 1)">
            <ArrowDown :size="16" aria-hidden="true" /><span class="visually-hidden">Move down</span>
          </BaseButton>
          <BaseButton variant="ghost" size="sm" icon @click="remove(entry)">
            <X :size="16" aria-hidden="true" /><span class="visually-hidden">Remove from collection</span>
          </BaseButton>
        </div>
      </li>
    </ol>
    <div v-else class="card-grid">
      <template v-for="entry in entries" :key="entry.itemId">
        <PlaceCard v-if="entry.place" :place="entry.place" />
        <article v-else class="idea">
          <CategoryBadge :category-id="entry.categoryId" />
          <h3>{{ entry.title }}</h3>
        </article>
      </template>
    </div>

    <CollectionEditor v-model:open="editorOpen" :collection="data.collection" @saved="onEdited" />
    <ModalDialog v-model:open="pickerOpen" title="Add from your bucket list" wide>
      <input
        v-model="pickerQuery"
        type="search"
        class="picker__search"
        placeholder="Filter your bucket list"
        aria-label="Filter"
      />
      <ul v-if="candidates.length" class="picker">
        <li v-for="item in candidates" :key="item.id" class="picker__item">
          <PlacePhoto :src="item.place?.photoUrl" :category-id="item.categoryId" ratio="1 / 1" class="entry__photo" />
          <span class="entry__text">
            <strong>{{ item.title }}</strong>
            <span class="subtle">{{ item.place?.address ?? item.notes }}</span>
          </span>
          <BaseButton size="sm" variant="secondary" @click="add(item.id)"
            ><Plus :size="14" aria-hidden="true" /> Add</BaseButton
          >
        </li>
      </ul>
      <p v-else class="subtle picker__empty">
        Nothing left to add. <RouterLink :to="{ name: 'discover' }">Discover more places</RouterLink>.
      </p>
    </ModalDialog>
  </div>
</template>

<style scoped>
.loading {
  padding: var(--space-8);
  text-align: center;
  color: var(--color-ink-muted);
}
.head {
  margin-bottom: var(--space-6);
  padding: var(--space-6) var(--space-5);
  border-radius: var(--radius-xl);
  color: #fff;
  background:
    radial-gradient(circle at 90% 0%, rgb(255 194 61 / 0.5), transparent 40%),
    linear-gradient(150deg, var(--color-primary), var(--color-night) 85%);
}
.head__text {
  display: grid;
  justify-items: start;
  gap: var(--space-3);
  max-width: 720px;
}
.head__kicker {
  color: rgb(255 255 255 / 0.75);
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
}
.head h1 {
  font-size: clamp(2rem, 1.3rem + 2.6vw, 3.4rem);
  font-weight: 800;
}
.head__description {
  color: rgb(255 255 255 / 0.85);
  white-space: pre-line;
}
.head__owner {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-weight: var(--weight-bold);
}
.head__actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.toolbar {
  align-items: center;
}
.entries {
  display: grid;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  list-style: none;
}
.entry,
.picker__item {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.entry__number {
  flex: none;
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--color-night);
  color: var(--color-sun);
  font-weight: 800;
  font-size: var(--text-sm);
}
.entry__photo {
  flex: none;
  width: 56px;
  border-radius: var(--radius-sm);
}
.entry__text {
  flex: 1;
  min-width: 0;
  display: grid;
  gap: 4px;
}
.entry__text .subtle {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.entry__title {
  font-weight: var(--weight-bold);
}
.entry__title:hover {
  color: var(--color-primary);
}
.entry__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.entry__actions {
  display: flex;
}
.idea {
  display: grid;
  align-content: start;
  justify-items: start;
  gap: var(--space-2);
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.picker__search {
  width: 100%;
  margin-bottom: var(--space-3);
  padding: 0.7rem 1rem;
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-pill);
}
.picker {
  display: grid;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  list-style: none;
}
.picker__item {
  box-shadow: none;
  background: var(--color-bg);
}
.picker__empty a {
  color: var(--color-primary);
  font-weight: var(--weight-bold);
}
</style>
