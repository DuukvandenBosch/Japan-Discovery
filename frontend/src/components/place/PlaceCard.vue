<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { BookmarkCheck, BookmarkPlus, Star } from 'lucide-vue-next'
import type { PlaceSummary } from '@/api/types'
import { openSaveDialog } from '@/composables/useSaveFlow'
import { formatDistance } from '@/lib/format'
import { useAuthStore } from '@/stores/auth'
import CategoryBadge from './CategoryBadge.vue'
import PlacePhoto from './PlacePhoto.vue'

const props = defineProps<{ place: PlaceSummary; distance?: number | null; highlighted?: boolean }>()

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const price = computed(() => (props.place.priceLevel ? '$'.repeat(Math.min(props.place.priceLevel, 4)) : ''))

function save() {
  if (!auth.isAuthenticated) {
    void router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  openSaveDialog(props.place)
}
</script>

<template>
  <article class="card" :class="{ 'card--highlight': highlighted }">
    <PlacePhoto :src="place.photoUrl" :category-id="place.categoryId" class="card__photo">
      <span class="card__category"><CategoryBadge :category-id="place.categoryId" solid /></span>
    </PlacePhoto>
    <RouterLink
      v-if="place.savedItemId"
      :to="{ name: 'bucket-item', params: { id: place.savedItemId } }"
      class="card__save card__save--saved"
    >
      <BookmarkCheck :size="18" aria-hidden="true" />
      <span class="visually-hidden">Saved – open in your bucket list</span>
    </RouterLink>
    <button v-else type="button" class="card__save" @click="save">
      <BookmarkPlus :size="18" aria-hidden="true" />
      <span class="visually-hidden">Save {{ place.name }} to your bucket list</span>
    </button>
    <div class="card__body">
      <h3 class="card__title">
        <RouterLink :to="{ name: 'place', params: { id: place.id } }" class="card__link">{{ place.name }}</RouterLink>
      </h3>
      <p v-if="place.address" class="card__address">{{ place.address }}</p>
      <p class="card__meta">
        <span v-if="place.rating" class="card__rating">
          <Star :size="14" aria-hidden="true" />
          {{ place.rating.toFixed(1) }}
          <span v-if="place.ratingCount" class="subtle">({{ place.ratingCount.toLocaleString() }})</span>
        </span>
        <span v-if="price">{{ price }}</span>
        <span v-if="distance != null">{{ formatDistance(distance) }}</span>
      </p>
    </div>
  </article>
</template>

<style scoped>
.card {
  position: relative;
  display: flex;
  flex-direction: column;
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  transition:
    transform var(--duration) var(--ease),
    box-shadow var(--duration) var(--ease);
}
.card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md);
}
.card:hover :deep(img) {
  transform: scale(1.05);
}
.card--highlight {
  box-shadow:
    0 0 0 3px var(--color-sun),
    var(--shadow-md);
}
.card__category {
  position: absolute;
  left: var(--space-3);
  bottom: var(--space-3);
}
.card__save {
  position: absolute;
  z-index: 2;
  top: var(--space-3);
  right: var(--space-3);
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border: 0;
  border-radius: 50%;
  background: rgb(255 255 255 / 0.92);
  color: var(--color-ink);
  box-shadow: var(--shadow-md);
  cursor: pointer;
  transition: transform var(--duration) var(--ease);
}
.card__save:hover {
  transform: scale(1.08);
}
.card__save--saved {
  background: var(--color-sun);
}
.card__body {
  display: grid;
  gap: 4px;
  padding: var(--space-4);
}
.card__title {
  font-size: var(--text-lg);
  line-height: 1.2;
}
.card__link::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 1;
}
.card__address {
  overflow: hidden;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  margin-top: 2px;
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
.card__rating {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.card__rating svg {
  color: var(--color-sun);
  fill: var(--color-sun);
}
</style>
