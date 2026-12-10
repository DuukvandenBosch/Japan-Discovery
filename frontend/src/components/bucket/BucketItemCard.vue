<script setup lang="ts">
import { Flame, MapPin } from 'lucide-vue-next'
import type { BucketItem } from '@/api/types'
import CategoryBadge from '@/components/place/CategoryBadge.vue'
import PlacePhoto from '@/components/place/PlacePhoto.vue'
import StatusBadge from '@/components/place/StatusBadge.vue'
import { formatDate, PRIORITY_LABELS } from '@/lib/format'

defineProps<{ item: BucketItem; highlighted?: boolean }>()
</script>

<template>
  <article class="item" :class="{ 'item--highlight': highlighted, 'item--visited': item.status === 'VISITED' }">
    <PlacePhoto :src="item.place?.photoUrl" :category-id="item.categoryId" class="item__photo">
      <span class="item__status"><StatusBadge :status="item.status" /></span>
      <span v-if="item.priority === 3" class="item__must"><Flame :size="13" aria-hidden="true" /> Must do</span>
    </PlacePhoto>
    <div class="item__body">
      <CategoryBadge :category-id="item.categoryId" />
      <h3 class="item__title">
        <RouterLink :to="{ name: 'bucket-item', params: { id: item.id } }" class="item__link">{{
          item.title
        }}</RouterLink>
      </h3>
      <p v-if="item.place?.address" class="item__address">
        <MapPin :size="13" aria-hidden="true" /> {{ item.place.address }}
      </p>
      <p v-else-if="item.notes" class="item__address">{{ item.notes }}</p>
      <ul v-if="item.tags.length" class="item__tags">
        <li v-for="tag in item.tags" :key="tag">#{{ tag }}</li>
      </ul>
      <p class="item__foot subtle">
        <template v-if="item.visitCount">
          Visited {{ item.visitCount }}× · last {{ formatDate(item.lastVisitedOn) }}
        </template>
        <template v-else>{{ PRIORITY_LABELS[item.priority] }}</template>
      </p>
    </div>
  </article>
</template>

<style scoped>
.item {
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
.item:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md);
}
.item--highlight {
  box-shadow:
    0 0 0 3px var(--color-sun),
    var(--shadow-md);
}
.item--visited .item__photo {
  filter: saturate(0.75);
}
.item__photo {
  aspect-ratio: 16 / 10 !important;
}
.item__status {
  position: absolute;
  top: var(--space-3);
  left: var(--space-3);
}
.item__must {
  position: absolute;
  top: var(--space-3);
  right: var(--space-3);
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 9px;
  border-radius: var(--radius-pill);
  background: var(--color-sun);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
}
.item__body {
  display: grid;
  justify-items: start;
  gap: 6px;
  padding: var(--space-4);
}
.item__title {
  font-size: var(--text-lg);
  line-height: 1.2;
}
.item__link::after {
  content: '';
  position: absolute;
  inset: 0;
}
.item__address {
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
}
.item__address svg {
  display: inline;
  vertical-align: -2px;
}
.item__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.item__tags li {
  padding: 1px 8px;
  border-radius: var(--radius-pill);
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
}
</style>
