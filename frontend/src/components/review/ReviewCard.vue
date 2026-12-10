<script setup lang="ts">
import { Pencil, Trash2 } from 'lucide-vue-next'
import type { Review } from '@/api/types'
import PlacePhoto from '@/components/place/PlacePhoto.vue'
import StarRating from '@/components/ui/StarRating.vue'
import UserAvatar from '@/components/ui/UserAvatar.vue'
import { formatDate, relativeTime } from '@/lib/format'

withDefaults(defineProps<{ review: Review; showPlace?: boolean }>(), { showPlace: false })
defineEmits<{ edit: []; remove: [] }>()
</script>

<template>
  <article class="review">
    <RouterLink v-if="showPlace" :to="{ name: 'place', params: { id: review.place.id } }" class="review__place">
      <PlacePhoto
        :src="review.place.photoUrl"
        :category-id="review.place.categoryId"
        ratio="1 / 1"
        class="review__thumb"
      />
      <span>
        <strong>{{ review.place.name }}</strong>
        <span class="subtle review__address">{{ review.place.address }}</span>
      </span>
    </RouterLink>
    <header class="review__head">
      <RouterLink :to="{ name: 'user', params: { handle: review.author.handle } }" class="review__author">
        <UserAvatar :name="review.author.displayName" :size="32" />
        <span>
          <strong>{{ review.author.displayName }}</strong>
          <span class="subtle"> · {{ relativeTime(review.createdAt) }}</span>
        </span>
      </RouterLink>
      <StarRating :model-value="review.rating" readonly :size="15" />
    </header>
    <p class="review__body">{{ review.body }}</p>
    <div v-if="review.photos.length" class="review__photos">
      <a v-for="photo in review.photos" :key="photo.id" :href="photo.url" target="_blank" rel="noopener">
        <img :src="photo.url" alt="Photo from this visit" loading="lazy" />
      </a>
    </div>
    <footer class="review__foot">
      <span v-if="review.visitedOn" class="subtle">Visited {{ formatDate(review.visitedOn) }}</span>
      <span v-if="review.mine" class="review__actions">
        <button type="button" class="review__action" @click="$emit('edit')">
          <Pencil :size="14" aria-hidden="true" /> Edit
        </button>
        <button type="button" class="review__action review__action--danger" @click="$emit('remove')">
          <Trash2 :size="14" aria-hidden="true" /> Delete
        </button>
      </span>
    </footer>
  </article>
</template>

<style scoped>
.review {
  display: grid;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.review__place {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--color-line);
}
.review__place > span {
  display: grid;
  min-width: 0;
}
.review__address {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.review__thumb {
  flex: none;
  width: 44px;
  border-radius: var(--radius-sm);
}
.review__head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
}
.review__author {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--text-sm);
}
.review__body {
  white-space: pre-line;
}
.review__photos {
  display: flex;
  gap: var(--space-2);
  overflow-x: auto;
}
.review__photos img {
  width: 96px;
  height: 96px;
  object-fit: cover;
  border-radius: var(--radius-sm);
}
.review__foot {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: var(--space-2);
}
.review__actions {
  display: flex;
  gap: var(--space-1);
}
.review__action {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border: 0;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--color-ink-muted);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  cursor: pointer;
}
.review__action:hover {
  background: var(--color-surface-2);
  color: var(--color-ink);
}
.review__action--danger:hover {
  background: var(--color-danger-soft);
  color: var(--color-danger);
}
</style>
