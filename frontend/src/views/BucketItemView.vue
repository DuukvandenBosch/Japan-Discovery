<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, BookOpen, Check, FolderHeart, Luggage, MapPin, Pencil, Plus, Trash2 } from 'lucide-vue-next'
import { bucketApi, collectionsApi, journalApi, tripsApi } from '@/api/endpoints'
import type { BucketItem, ItemStatus, Visit } from '@/api/types'
import ItemEditor from '@/components/bucket/ItemEditor.vue'
import VisitCard from '@/components/bucket/VisitCard.vue'
import VisitDialog from '@/components/bucket/VisitDialog.vue'
import CategoryBadge from '@/components/place/CategoryBadge.vue'
import PlacePhoto from '@/components/place/PlacePhoto.vue'
import ReviewDialog from '@/components/review/ReviewDialog.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import SelectField from '@/components/ui/SelectField.vue'
import { useToast } from '@/composables/useToast'
import { formatDateRange, PRIORITY_LABELS, STATUS_LABELS } from '@/lib/format'
import { refreshPersonalData } from '@/lib/queries'
import { setPageTitle } from '@/router'

const route = useRoute()
const router = useRouter()
const client = useQueryClient()
const toast = useToast()

const id = computed(() => String(route.params.id))

const {
  data: item,
  isPending,
  isError
} = useQuery({
  queryKey: computed(() => ['bucket', 'item', id.value]),
  queryFn: () => bucketApi.get(id.value)
})
const { data: visits } = useQuery({
  queryKey: computed(() => ['bucket', 'visits', id.value]),
  queryFn: () => journalApi.visits(id.value)
})
const { data: collections } = useQuery({ queryKey: ['collections', 'mine'], queryFn: collectionsApi.mine })
const { data: trips } = useQuery({ queryKey: ['trips'], queryFn: tripsApi.list })

watch(item, (value) => value && setPageTitle(value.title))

const editorOpen = ref(false)
const visitOpen = ref(false)
const editingVisit = ref<Visit | null>(null)
const reviewOpen = ref(false)
const reviewVisit = ref<Visit | null>(null)
const tripId = ref('')
const addingToTrip = ref(false)

const statusOptions = (['WANT', 'PLANNED', 'VISITED'] as const).map((s) => ({ value: s, label: STATUS_LABELS[s] }))
const tripOptions = computed(() => [
  { value: '', label: 'Choose a trip' },
  ...(trips.value ?? []).map((t) => ({ value: t.id, label: `${t.name} · ${formatDateRange(t.startDate, t.endDate)}` }))
])

async function refresh() {
  await refreshPersonalData(client)
}

const status = computed({
  get: () => item.value?.status ?? 'WANT',
  set: (value: ItemStatus) => void setStatus(value)
})

async function setStatus(value: ItemStatus) {
  if (!item.value || value === item.value.status) return
  try {
    const updated = await bucketApi.update(item.value.id, { status: value })
    client.setQueryData(['bucket', 'item', id.value], updated)
    await refresh()
  } catch (e) {
    toast.error(e)
  }
}

async function onEdited(updated: BucketItem) {
  client.setQueryData(['bucket', 'item', id.value], updated)
  toast.success('Saved')
  await refresh()
}

async function remove() {
  if (!item.value) return
  if (!window.confirm(`Remove “${item.value.title}” from your bucket list? Its visits and photos are deleted too.`))
    return
  try {
    await bucketApi.remove(item.value.id)
    toast.success('Removed from your bucket list')
    await router.push({ name: 'bucket-list' })
    await refresh()
  } catch (e) {
    toast.error(e)
  }
}

async function toggleCollection(collectionId: string) {
  if (!item.value) return
  const inside = item.value.collectionIds.includes(collectionId)
  try {
    if (inside) await collectionsApi.removeItem(collectionId, item.value.id)
    else await collectionsApi.addItem(collectionId, item.value.id)
    await refresh()
  } catch (e) {
    toast.error(e)
  }
}

async function addToTrip() {
  if (!item.value || !tripId.value) return
  addingToTrip.value = true
  try {
    const detail = await tripsApi.addPlan(tripId.value, { bucketListItemId: item.value.id })
    client.setQueryData(['trip', tripId.value], detail)
    toast.success(`Added to ${detail.trip.name}`)
    tripId.value = ''
    await refresh()
  } catch (e) {
    toast.error(e)
  } finally {
    addingToTrip.value = false
  }
}

function logVisit(visit: Visit | null = null) {
  editingVisit.value = visit
  visitOpen.value = true
}

async function onVisitSaved() {
  toast.success(editingVisit.value ? 'Visit updated' : 'Visit logged – nice!')
  await refresh()
}

async function removeVisit(visit: Visit) {
  if (!window.confirm('Delete this visit and its photos?')) return
  try {
    await journalApi.removeVisit(visit.id)
    await refresh()
  } catch (e) {
    toast.error(e)
  }
}

function publish(visit: Visit) {
  reviewVisit.value = visit
  reviewOpen.value = true
}

async function onReviewSaved() {
  toast.success('Review published')
  await refresh()
  await client.invalidateQueries({ queryKey: ['community'] })
}
</script>

<template>
  <div v-if="isPending" class="loading" aria-busy="true">Loading…</div>
  <EmptyState
    v-else-if="isError || !item"
    :icon="MapPin"
    title="Item not found"
    description="It may have been removed."
  >
    <BaseButton :to="{ name: 'bucket-list' }">Back to your bucket list</BaseButton>
  </EmptyState>
  <div v-else class="detail">
    <RouterLink :to="{ name: 'bucket-list' }" class="back"
      ><ArrowLeft :size="18" aria-hidden="true" /> Bucket list</RouterLink
    >

    <header class="head">
      <PlacePhoto
        :src="item.place?.photoUrl"
        :category-id="item.categoryId"
        :alt="item.title"
        ratio="auto"
        class="head__photo"
      />
      <div class="head__text">
        <div class="head__badges">
          <CategoryBadge :category-id="item.categoryId" />
          <span class="head__priority">{{ PRIORITY_LABELS[item.priority] }}</span>
        </div>
        <h1>{{ item.title }}</h1>
        <p v-if="item.place?.address" class="muted">
          <MapPin :size="15" class="inline" aria-hidden="true" /> {{ item.place.address }}
        </p>
        <ul v-if="item.tags.length" class="tags">
          <li v-for="tag in item.tags" :key="tag">
            <RouterLink :to="{ name: 'bucket-list', query: { tag } }">#{{ tag }}</RouterLink>
          </li>
        </ul>
        <SegmentedControl v-model="status" label="Status" :options="statusOptions" />
        <div class="head__actions">
          <BaseButton
            v-if="item.place"
            variant="secondary"
            size="sm"
            :to="{ name: 'place', params: { id: item.place.id } }"
          >
            <MapPin :size="15" aria-hidden="true" /> Place page
          </BaseButton>
          <BaseButton variant="secondary" size="sm" @click="editorOpen = true">
            <Pencil :size="15" aria-hidden="true" /> Edit
          </BaseButton>
          <BaseButton variant="danger" size="sm" @click="remove"
            ><Trash2 :size="15" aria-hidden="true" /> Remove</BaseButton
          >
        </div>
      </div>
    </header>

    <div class="layout">
      <section class="journal">
        <div class="section-title">
          <h2><BookOpen :size="22" class="inline" aria-hidden="true" /> Journal</h2>
          <BaseButton @click="logVisit()"><Plus :size="16" aria-hidden="true" /> Log a visit</BaseButton>
        </div>
        <p v-if="item.notes" class="notes">{{ item.notes }}</p>
        <div v-if="visits?.length" class="timeline">
          <VisitCard
            v-for="visit in visits"
            :key="visit.id"
            :visit="visit"
            :place-id="item.place?.id ?? null"
            :can-review="!!item.place"
            @edit="logVisit(visit)"
            @remove="removeVisit(visit)"
            @review="publish(visit)"
            @changed="refresh"
          />
        </div>
        <EmptyState
          v-else
          compact
          :icon="BookOpen"
          title="No visits yet"
          description="When you go, log it here with notes and photos. Your journal stays private."
        />
      </section>

      <aside class="side">
        <section class="panel">
          <h2 class="panel__title"><FolderHeart :size="18" aria-hidden="true" /> Collections</h2>
          <div v-if="collections?.length" class="toggles">
            <button
              v-for="c in collections"
              :key="c.id"
              type="button"
              class="toggle"
              :aria-pressed="item.collectionIds.includes(c.id)"
              @click="toggleCollection(c.id)"
            >
              <Check v-if="item.collectionIds.includes(c.id)" :size="14" aria-hidden="true" />
              {{ c.name }}
            </button>
          </div>
          <p v-else class="subtle">
            Group items into themed lists.
            <RouterLink :to="{ name: 'collections' }" class="link">Create a collection</RouterLink>
          </p>
        </section>

        <section class="panel">
          <h2 class="panel__title"><Luggage :size="18" aria-hidden="true" /> Add to a trip</h2>
          <template v-if="trips?.length">
            <SelectField v-model="tripId" label="Trip" hide-label :options="tripOptions" />
            <BaseButton :disabled="!tripId" :loading="addingToTrip" block @click="addToTrip"
              >Add to itinerary</BaseButton
            >
          </template>
          <p v-else class="subtle">
            Planning a trip? <RouterLink :to="{ name: 'trips' }" class="link">Create one</RouterLink> and add this to a
            day.
          </p>
        </section>
      </aside>
    </div>

    <ItemEditor v-model:open="editorOpen" :item="item" @saved="onEdited" />
    <VisitDialog v-model:open="visitOpen" :item-id="item.id" :visit="editingVisit" @saved="onVisitSaved" />
    <ReviewDialog
      v-if="item.place"
      v-model:open="reviewOpen"
      :place-id="item.place.id"
      :place-name="item.place.name"
      :visit="reviewVisit"
      @saved="onReviewSaved"
    />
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
.back:hover {
  color: var(--color-ink);
}
.inline {
  display: inline;
  vertical-align: -3px;
}
.head {
  display: grid;
  gap: var(--space-5);
  padding: var(--space-4);
  border-radius: var(--radius-xl);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.head__photo {
  min-height: 220px;
  border-radius: var(--radius-lg);
}
.head__text {
  display: grid;
  align-content: center;
  justify-items: start;
  gap: var(--space-3);
}
.head__text h1 {
  font-size: var(--text-2xl);
  font-weight: 800;
}
.head__badges {
  display: flex;
  gap: var(--space-2);
  align-items: center;
}
.head__priority {
  color: var(--color-ink-subtle);
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
}
.head__actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.tags a {
  padding: 2px 10px;
  border-radius: var(--radius-pill);
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
}
.layout {
  display: grid;
  gap: var(--space-6);
  margin-top: var(--space-6);
}
.notes {
  margin-bottom: var(--space-5);
  padding: var(--space-4);
  border-left: 4px solid var(--color-sun);
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  background: var(--color-sun-soft);
  white-space: pre-line;
}
.timeline {
  display: grid;
  gap: var(--space-4);
  padding-left: 2px;
  border-left: 2px dashed var(--color-line-strong);
}
.side {
  display: grid;
  gap: var(--space-4);
  align-content: start;
}
.panel {
  display: grid;
  gap: var(--space-3);
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.panel__title {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--text-lg);
}
.toggles {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.toggle {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 0.4rem 0.85rem;
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
  cursor: pointer;
}
.toggle[aria-pressed='true'] {
  border-color: var(--color-primary);
  background: var(--color-primary);
  color: #fff;
}
.link {
  color: var(--color-primary);
  font-weight: var(--weight-bold);
}
@media (min-width: 900px) {
  .head {
    grid-template-columns: minmax(0, 0.9fr) minmax(0, 1.1fr);
  }
  .head__text {
    padding: var(--space-4);
  }
  .layout {
    grid-template-columns: minmax(0, 1fr) 340px;
  }
}
</style>
