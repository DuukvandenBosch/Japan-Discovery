<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoute, useRouter } from 'vue-router'
import { FolderHeart, Lightbulb, MapPin, MessageSquareQuote, Search } from 'lucide-vue-next'
import { collectionsApi, communityApi } from '@/api/endpoints'
import CollectionCard from '@/components/collection/CollectionCard.vue'
import SuggestionForm from '@/components/community/SuggestionForm.vue'
import CategoryBadge from '@/components/place/CategoryBadge.vue'
import ReviewCard from '@/components/review/ReviewCard.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import PageHeader from '@/components/ui/PageHeader.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import SkeletonGrid from '@/components/ui/SkeletonGrid.vue'
import UserAvatar from '@/components/ui/UserAvatar.vue'
import { useToast } from '@/composables/useToast'
import { relativeTime } from '@/lib/format'
import { useAuthStore } from '@/stores/auth'

type Tab = 'collections' | 'reviews' | 'ideas'
const TABS: readonly Tab[] = ['collections', 'reviews', 'ideas']

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const client = useQueryClient()
const toast = useToast()

const tab = computed({
  get: (): Tab => TABS.find((t) => t === route.query.tab) ?? 'collections',
  set: (value: Tab) => void router.replace({ query: { tab: value === 'collections' ? undefined : value } })
})

const draft = ref('')
const q = ref('')
let timer: ReturnType<typeof setTimeout> | undefined
watch(draft, (value) => {
  clearTimeout(timer)
  timer = setTimeout(() => (q.value = value.trim()), 300)
})

const collections = useQuery({
  queryKey: computed(() => ['community', 'collections', q.value]),
  queryFn: () => collectionsApi.publicList(q.value || undefined),
  enabled: computed(() => tab.value === 'collections')
})
const reviews = useQuery({
  queryKey: ['community', 'reviews'],
  queryFn: communityApi.reviews,
  enabled: computed(() => tab.value === 'reviews')
})
const suggestions = useQuery({
  queryKey: ['community', 'suggestions'],
  queryFn: communityApi.suggestions,
  enabled: computed(() => tab.value === 'ideas')
})

async function onSuggested() {
  toast.success('Thanks for sharing!')
  await client.invalidateQueries({ queryKey: ['community', 'suggestions'] })
}

function mapsLink(lat: number, lng: number) {
  return `https://www.openstreetmap.org/?mlat=${lat}&mlon=${lng}#map=17/${lat}/${lng}`
}
</script>

<template>
  <div>
    <PageHeader
      eyebrow="Community"
      title="Get inspired by other travellers"
      description="Public collections, honest reviews and hidden gems – shared by people who've been there."
    />

    <SegmentedControl
      v-model="tab"
      label="Community sections"
      class="tabs"
      :options="[
        { value: 'collections', label: 'Collections' },
        { value: 'reviews', label: 'Reviews' },
        { value: 'ideas', label: 'Hidden gems' }
      ]"
    />

    <section v-if="tab === 'collections'">
      <label class="search">
        <Search :size="18" aria-hidden="true" />
        <span class="visually-hidden">Search collections</span>
        <input
          v-model="draft"
          type="search"
          placeholder="Search collections – “ramen”, “Lisbon”, “hikes”…"
          maxlength="100"
        />
      </label>
      <SkeletonGrid v-if="collections.isPending.value" :count="3" />
      <EmptyState
        v-else-if="!collections.data.value?.length"
        :icon="FolderHeart"
        :title="q ? 'No collections match' : 'No public collections yet'"
        description="Make one of your collections public to be the first."
      >
        <BaseButton v-if="auth.isAuthenticated" :to="{ name: 'collections' }">Your collections</BaseButton>
      </EmptyState>
      <div v-else class="card-grid">
        <CollectionCard v-for="c in collections.data.value" :key="c.id" :collection="c" show-owner />
      </div>
    </section>

    <section v-else-if="tab === 'reviews'">
      <SkeletonGrid v-if="reviews.isPending.value" :count="3" />
      <EmptyState
        v-else-if="!reviews.data.value?.length"
        :icon="MessageSquareQuote"
        title="No reviews yet"
        description="Log a visit on your bucket list and publish it as a review."
      />
      <div v-else class="reviews">
        <ReviewCard v-for="review in reviews.data.value" :key="review.id" :review="review" show-place />
      </div>
    </section>

    <section v-else class="ideas">
      <div class="ideas__list">
        <SkeletonGrid v-if="suggestions.isPending.value" :count="2" />
        <EmptyState
          v-else-if="!suggestions.data.value?.length"
          compact
          :icon="Lightbulb"
          title="No suggestions yet"
          description="Share a place you love that others might not know about."
        />
        <template v-else>
          <article v-for="s in suggestions.data.value" :key="s.id" class="idea">
            <header class="idea__head">
              <CategoryBadge :category-id="s.categoryId" />
              <span class="subtle">{{ relativeTime(s.createdAt) }}</span>
            </header>
            <h3>{{ s.name }}</h3>
            <p v-if="s.address" class="idea__address"><MapPin :size="14" aria-hidden="true" /> {{ s.address }}</p>
            <p v-if="s.description" class="idea__description">{{ s.description }}</p>
            <footer class="idea__foot">
              <RouterLink :to="{ name: 'user', params: { handle: s.suggestedByHandle } }" class="idea__author">
                <UserAvatar :name="s.suggestedByName" :size="24" /> {{ s.suggestedByName }}
              </RouterLink>
              <a
                v-if="s.lat != null && s.lng != null"
                :href="mapsLink(s.lat, s.lng)"
                target="_blank"
                rel="noopener"
                class="idea__map"
              >
                View on map
              </a>
              <RouterLink
                :to="{ name: 'discover', query: { q: s.address ? `${s.name} ${s.address}` : s.name } }"
                class="idea__map"
              >
                Find &amp; save
              </RouterLink>
            </footer>
          </article>
        </template>
      </div>
      <aside>
        <SuggestionForm v-if="auth.isAuthenticated" @created="onSuggested" />
        <div v-else class="join">
          <h3>Got a hidden gem?</h3>
          <p class="muted">Sign in to suggest places to other travellers.</p>
          <BaseButton :to="{ name: 'login', query: { redirect: route.fullPath } }">Sign in</BaseButton>
        </div>
      </aside>
    </section>
  </div>
</template>

<style scoped>
.tabs {
  margin-bottom: var(--space-5);
}
.search {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  max-width: 560px;
  min-height: 48px;
  margin-bottom: var(--space-5);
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
.reviews {
  columns: 340px;
  column-gap: var(--space-4);
}
.reviews > * {
  margin-bottom: var(--space-4);
  break-inside: avoid;
}
.ideas {
  display: grid;
  gap: var(--space-5);
}
.ideas__list {
  display: grid;
  gap: var(--space-3);
  align-content: start;
}
.idea {
  display: grid;
  gap: var(--space-2);
  padding: var(--space-4) var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.idea__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.idea h3 {
  font-size: var(--text-lg);
}
.idea__address {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
}
.idea__description {
  white-space: pre-line;
}
.idea__foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
  margin-top: var(--space-1);
  font-size: var(--text-sm);
}
.idea__author {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-right: auto;
  font-weight: var(--weight-bold);
}
.idea__map {
  color: var(--color-primary);
  font-weight: var(--weight-bold);
}
.join {
  display: grid;
  justify-items: start;
  gap: var(--space-3);
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-night);
  color: #fff;
}
.join .muted {
  color: rgb(255 255 255 / 0.7);
}
@media (min-width: 1000px) {
  .ideas {
    grid-template-columns: minmax(0, 1fr) 380px;
    align-items: start;
  }
  .ideas aside {
    position: sticky;
    top: calc(var(--topbar-height) + var(--space-4));
  }
}
</style>
