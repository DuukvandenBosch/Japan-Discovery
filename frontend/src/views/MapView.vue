<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useRouter } from 'vue-router'
import { LocateFixed, RefreshCw } from 'lucide-vue-next'
import { bucketApi, placesApi } from '@/api/endpoints'
import type { PlaceSummary } from '@/api/types'
import MapCanvas from '@/components/map/MapCanvas.vue'
import type { MapView } from '@/components/map/types'
import BucketItemCard from '@/components/bucket/BucketItemCard.vue'
import CategoryChips from '@/components/place/CategoryChips.vue'
import PlaceCard from '@/components/place/PlaceCard.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import { useGeolocation } from '@/composables/useGeolocation'
import { useToast } from '@/composables/useToast'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()
const geo = useGeolocation()
const toast = useToast()

const layer = ref<'mine' | 'explore'>(auth.isAuthenticated ? 'mine' : 'explore')
const category = ref<number | null>(null)
const selectedId = ref<string | null>(null)
const center = ref<{ lat: number; lng: number } | null>(null)
const lastView = ref<MapView | null>(null)
const explored = ref<PlaceSummary[]>([])
const exploring = ref(false)
const moved = ref(false)

const { data: items } = useQuery({
  queryKey: ['bucket', 'list', {}],
  queryFn: () => bucketApi.list(),
  enabled: computed(() => auth.isAuthenticated)
})

const mine = computed(() =>
  (items.value ?? []).filter((i) => i.place && (category.value === null || i.categoryId === category.value))
)

const markers = computed(() =>
  layer.value === 'mine'
    ? mine.value.map((i) => ({
        id: i.id,
        lat: i.place!.lat,
        lng: i.place!.lng,
        title: i.title,
        categoryId: i.categoryId,
        muted: i.status === 'VISITED'
      }))
    : explored.value.map((p) => ({ id: p.id, lat: p.lat, lng: p.lng, title: p.name, categoryId: p.categoryId }))
)

const selectedItem = computed(() => mine.value.find((i) => i.id === selectedId.value))
const selectedPlace = computed(() => explored.value.find((p) => p.id === selectedId.value))

function onMove(view: MapView) {
  lastView.value = view
  moved.value = true
}

async function exploreHere() {
  const view = lastView.value
  if (!view) return
  layer.value = 'explore'
  exploring.value = true
  try {
    explored.value = await placesApi.nearby(view.lat, view.lng, Math.max(100, view.radius), category.value ?? undefined)
    moved.value = false
    if (!explored.value.length) toast.info('No places found here. Zoom out or try another category.')
  } catch (e) {
    toast.error(e)
  } finally {
    exploring.value = false
  }
}

async function locate() {
  const position = await geo.locate()
  if (position) {
    center.value = { ...position }
    layer.value = 'explore'
  }
}

watch(category, () => {
  selectedId.value = null
  if (layer.value === 'explore' && lastView.value) void exploreHere()
})
watch(layer, () => (selectedId.value = null))
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <SegmentedControl
        v-if="auth.isAuthenticated"
        v-model="layer"
        label="Layer"
        :options="[
          { value: 'mine', label: 'My places' },
          { value: 'explore', label: 'Explore' }
        ]"
      />
      <CategoryChips v-model="category" all-label="All" class="toolbar__chips" />
    </div>
    <FormAlert v-if="geo.error.value" :message="geo.error.value" tone="info" />

    <div class="stage">
      <MapCanvas
        :markers="markers"
        :selected-id="selectedId"
        :center="center"
        :fit="layer === 'mine'"
        height="100%"
        @select="selectedId = $event"
        @moveend="onMove"
      />
      <div class="stage__controls">
        <BaseButton
          v-if="moved || (layer === 'explore' && !explored.length)"
          variant="dark"
          :loading="exploring"
          @click="exploreHere"
        >
          <RefreshCw :size="16" aria-hidden="true" /> Search this area
        </BaseButton>
        <BaseButton variant="secondary" icon :loading="geo.locating.value" @click="locate">
          <LocateFixed :size="18" aria-hidden="true" /><span class="visually-hidden">Go to my location</span>
        </BaseButton>
      </div>
      <div v-if="selectedItem || selectedPlace" class="stage__card">
        <BucketItemCard v-if="selectedItem" :item="selectedItem" />
        <PlaceCard v-else-if="selectedPlace" :place="selectedPlace" />
        <button type="button" class="stage__close" @click="selectedId = null">Close</button>
      </div>
      <p v-if="layer === 'mine' && !mine.length" class="stage__hint">
        Places you save show up here.
        <button type="button" @click="router.push({ name: 'discover' })">Find places</button>
      </p>
    </div>
  </div>
</template>

<style scoped>
.page {
  display: grid;
  gap: var(--space-3);
}
.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
}
.toolbar__chips {
  flex: 1;
  min-width: 0;
}
.stage {
  position: relative;
  height: calc(100dvh - var(--topbar-height) - var(--tabbar-height) - 150px);
  min-height: 420px;
}
.stage__controls {
  position: absolute;
  z-index: 500;
  top: var(--space-3);
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: var(--space-2);
}
.stage__card {
  position: absolute;
  z-index: 500;
  left: var(--space-3);
  right: var(--space-3);
  bottom: var(--space-3);
  display: grid;
  gap: var(--space-2);
  max-width: 340px;
  animation: rise var(--duration) var(--ease);
}
.stage__card :deep(article) {
  box-shadow: var(--shadow-lg);
}
.stage__close {
  justify-self: start;
  padding: 6px 14px;
  border: 0;
  border-radius: var(--radius-pill);
  background: var(--color-night);
  color: #fff;
  font-weight: var(--weight-bold);
  cursor: pointer;
}
.stage__hint {
  position: absolute;
  z-index: 500;
  left: 50%;
  bottom: var(--space-4);
  transform: translateX(-50%);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  box-shadow: var(--shadow-md);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}
.stage__hint button {
  border: 0;
  background: none;
  color: var(--color-primary);
  font-weight: var(--weight-bold);
  cursor: pointer;
}
@keyframes rise {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
}
@media (min-width: 1000px) {
  .stage {
    height: calc(100dvh - var(--topbar-height) - 160px);
  }
}
</style>
