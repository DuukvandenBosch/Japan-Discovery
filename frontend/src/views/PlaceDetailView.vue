<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft,
  BookmarkCheck,
  BookmarkPlus,
  ExternalLink,
  Globe,
  MapPin,
  MessageSquarePlus,
  Star
} from 'lucide-vue-next'
import { journalApi, placesApi } from '@/api/endpoints'
import type { Review } from '@/api/types'
import MapCanvas from '@/components/map/MapCanvas.vue'
import CategoryBadge from '@/components/place/CategoryBadge.vue'
import PlacePhoto from '@/components/place/PlacePhoto.vue'
import ReviewCard from '@/components/review/ReviewCard.vue'
import ReviewDialog from '@/components/review/ReviewDialog.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import { openSaveDialog } from '@/composables/useSaveFlow'
import { useToast } from '@/composables/useToast'
import { refreshPersonalData } from '@/lib/queries'
import { setPageTitle } from '@/router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const client = useQueryClient()
const toast = useToast()

const id = computed(() => String(route.params.id))

const { data, isPending, isError, error } = useQuery({
  queryKey: computed(() => ['place', id.value]),
  queryFn: () => placesApi.get(id.value)
})
const { data: reviews } = useQuery({
  queryKey: computed(() => ['place', id.value, 'reviews']),
  queryFn: () => placesApi.reviews(id.value)
})

watch(data, (detail) => detail && setPageTitle(detail.place.name))

const place = computed(() => data.value?.place)
const myReview = computed(() => reviews.value?.find((r) => r.mine) ?? null)
const marker = computed(() =>
  place.value
    ? [
        {
          id: place.value.id,
          lat: place.value.lat,
          lng: place.value.lng,
          title: place.value.name,
          categoryId: place.value.categoryId
        }
      ]
    : []
)

const reviewOpen = ref(false)
const editing = ref<Review | null>(null)

function requireAuth(): boolean {
  if (auth.isAuthenticated) return true
  void router.push({ name: 'login', query: { redirect: route.fullPath } })
  return false
}

function save() {
  if (place.value && requireAuth()) openSaveDialog(place.value)
}

function writeReview(review: Review | null = null) {
  if (!requireAuth()) return
  editing.value = review
  reviewOpen.value = true
}

async function onReviewSaved() {
  toast.success(editing.value ? 'Review updated' : 'Review published')
  await refreshPersonalData(client)
  await client.invalidateQueries({ queryKey: ['community'] })
}

async function removeReview(review: Review) {
  if (!window.confirm('Delete your review? This cannot be undone.')) return
  try {
    await journalApi.removeReview(review.id)
    toast.success('Review deleted')
    await refreshPersonalData(client)
  } catch (e) {
    toast.error(e)
  }
}
</script>

<template>
  <div v-if="isPending" class="loading" aria-busy="true">Loading place…</div>
  <EmptyState
    v-else-if="isError || !data || !place"
    :icon="MapPin"
    title="Place not found"
    :description="error?.message"
  >
    <BaseButton :to="{ name: 'discover' }">Back to Discover</BaseButton>
  </EmptyState>
  <article v-else class="place">
    <button type="button" class="back" @click="router.back()"><ArrowLeft :size="18" aria-hidden="true" /> Back</button>

    <header class="hero">
      <PlacePhoto
        :src="place.photoUrl"
        :category-id="place.categoryId"
        :alt="place.name"
        ratio="auto"
        class="hero__photo"
      />
      <div class="hero__shade" />
      <div class="hero__text">
        <CategoryBadge :category-id="place.categoryId" solid />
        <h1>{{ place.name }}</h1>
        <p v-if="place.address" class="hero__address"><MapPin :size="16" aria-hidden="true" /> {{ place.address }}</p>
      </div>
    </header>

    <div class="layout">
      <div class="main">
        <div class="actions">
          <BaseButton
            v-if="place.savedItemId"
            :to="{ name: 'bucket-item', params: { id: place.savedItemId } }"
            variant="dark"
            size="lg"
          >
            <BookmarkCheck :size="18" aria-hidden="true" /> On your bucket list
          </BaseButton>
          <BaseButton v-else size="lg" @click="save">
            <BookmarkPlus :size="18" aria-hidden="true" /> Save to bucket list
          </BaseButton>
          <BaseButton v-if="!myReview" variant="secondary" size="lg" @click="writeReview()">
            <MessageSquarePlus :size="18" aria-hidden="true" /> Write a review
          </BaseButton>
        </div>

        <dl class="stats">
          <div v-if="place.rating">
            <dt>Rating</dt>
            <dd><Star :size="16" class="star" aria-hidden="true" /> {{ place.rating.toFixed(1) }}</dd>
          </div>
          <div v-if="data.communityRating">
            <dt>Wanderlist rating</dt>
            <dd><Star :size="16" class="star" aria-hidden="true" /> {{ data.communityRating.toFixed(1) }}</dd>
          </div>
          <div>
            <dt>Saved by</dt>
            <dd>{{ data.saves }} {{ data.saves === 1 ? 'traveller' : 'travellers' }}</dd>
          </div>
          <div>
            <dt>Reviews</dt>
            <dd>{{ data.reviews }}</dd>
          </div>
        </dl>

        <p v-if="data.summary" class="summary">{{ data.summary }}</p>

        <section class="reviews">
          <h2 class="section-title">What travellers say</h2>
          <div v-if="reviews?.length" class="stack">
            <ReviewCard
              v-for="review in reviews"
              :key="review.id"
              :review="review"
              @edit="writeReview(review)"
              @remove="removeReview(review)"
            />
          </div>
          <EmptyState
            v-else
            compact
            :icon="MessageSquarePlus"
            title="No reviews yet"
            description="Been here? Your review helps the next traveller decide."
          />
        </section>
      </div>

      <aside class="side">
        <MapCanvas :markers="marker" height="280px" />
        <div class="links">
          <a v-if="data.website" :href="data.website" target="_blank" rel="noopener noreferrer" class="link">
            <Globe :size="18" aria-hidden="true" /> Website <ExternalLink :size="14" aria-hidden="true" />
          </a>
          <a v-if="data.mapsUrl" :href="data.mapsUrl" target="_blank" rel="noopener noreferrer" class="link">
            <MapPin :size="18" aria-hidden="true" /> Open in maps <ExternalLink :size="14" aria-hidden="true" />
          </a>
        </div>
        <p class="subtle">{{ data.attribution }}</p>
      </aside>
    </div>

    <ReviewDialog
      v-model:open="reviewOpen"
      :place-id="place.id"
      :place-name="place.name"
      :review="editing"
      @saved="onReviewSaved"
    />
  </article>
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
  margin-bottom: var(--space-3);
  padding: 6px 12px 6px 8px;
  border: 0;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--color-ink-muted);
  font-weight: var(--weight-bold);
  cursor: pointer;
}
.back:hover {
  background: var(--color-surface);
  color: var(--color-ink);
}
.hero {
  position: relative;
  min-height: clamp(260px, 42vw, 460px);
  border-radius: var(--radius-xl);
  overflow: hidden;
}
.hero__photo {
  position: absolute;
  inset: 0;
}
.hero__shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, transparent 35%, rgb(11 27 51 / 0.85));
}
.hero__text {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  display: grid;
  justify-items: start;
  gap: var(--space-2);
  padding: var(--space-5);
  color: #fff;
}
.hero__text h1 {
  font-size: clamp(2rem, 1.2rem + 3vw, 3.6rem);
  font-weight: 800;
  letter-spacing: -0.04em;
}
.hero__address {
  display: flex;
  align-items: center;
  gap: 6px;
  color: rgb(255 255 255 / 0.85);
}
.layout {
  display: grid;
  gap: var(--space-6);
  margin-top: var(--space-5);
}
.main {
  display: grid;
  gap: var(--space-5);
  align-content: start;
}
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: var(--space-3);
  margin: 0;
}
.stats div {
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.stats dt {
  color: var(--color-ink-subtle);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  text-transform: uppercase;
  letter-spacing: 0.06em;
}
.stats dd {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 2px 0 0;
  font-family: var(--font-display);
  font-size: var(--text-xl);
  font-weight: 800;
}
.star {
  color: var(--color-sun);
  fill: var(--color-sun);
}
.summary {
  font-size: var(--text-lg);
  color: var(--color-ink-muted);
}
.reviews {
  margin-top: var(--space-4);
}
.side {
  display: grid;
  gap: var(--space-3);
  align-content: start;
}
.links {
  display: grid;
  gap: var(--space-2);
}
.link {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
  font-weight: var(--weight-bold);
}
.link:hover {
  color: var(--color-primary);
}
@media (min-width: 1000px) {
  .layout {
    grid-template-columns: minmax(0, 1fr) 360px;
  }
  .side {
    position: sticky;
    top: calc(var(--topbar-height) + var(--space-4));
  }
}
</style>
