<script setup lang="ts">
import { computed, ref } from 'vue'
import { Globe, Link2, Lock } from 'lucide-vue-next'
import type { CollectionSummary } from '@/api/types'
import UserAvatar from '@/components/ui/UserAvatar.vue'

const props = withDefaults(defineProps<{ collection: CollectionSummary; showOwner?: boolean }>(), {
  showOwner: false
})

const failed = ref(false)
const ICONS = { PRIVATE: Lock, LINK: Link2, PUBLIC: Globe }
const LABELS = { PRIVATE: 'Private', LINK: 'Shared by link', PUBLIC: 'Public' }

// A stable, pleasant fallback gradient per collection.
const hue = computed(() => {
  let hash = 0
  for (const char of props.collection.id) hash = (hash * 33 + char.charCodeAt(0)) | 0
  return Math.abs(hash) % 360
})
</script>

<template>
  <article class="collection">
    <div class="collection__cover" :style="{ '--h': hue }">
      <img
        v-if="collection.coverUrl && !failed"
        :src="collection.coverUrl"
        alt=""
        loading="lazy"
        referrerpolicy="no-referrer"
        @error="failed = true"
      />
      <span class="collection__count"
        >{{ collection.itemCount }} {{ collection.itemCount === 1 ? 'place' : 'places' }}</span
      >
    </div>
    <div class="collection__body">
      <h3 class="collection__name">
        <RouterLink :to="{ name: 'collection', params: { id: collection.id } }" class="collection__link">
          {{ collection.name }}
        </RouterLink>
      </h3>
      <p v-if="collection.description" class="collection__description">{{ collection.description }}</p>
      <p class="collection__meta">
        <span v-if="showOwner" class="collection__owner">
          <UserAvatar :name="collection.owner.displayName" :size="22" />
          {{ collection.owner.displayName }}
        </span>
        <span v-else class="collection__visibility">
          <component :is="ICONS[collection.visibility]" :size="13" aria-hidden="true" />
          {{ LABELS[collection.visibility] }}
        </span>
      </p>
    </div>
  </article>
</template>

<style scoped>
.collection {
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
.collection:hover {
  transform: translateY(-3px) rotate(-0.4deg);
  box-shadow: var(--shadow-md);
}
.collection__cover {
  position: relative;
  aspect-ratio: 16 / 10;
  background:
    radial-gradient(circle at 80% 20%, hsl(calc(var(--h) + 40) 90% 70%), transparent 45%),
    linear-gradient(135deg, hsl(var(--h) 70% 45%), hsl(calc(var(--h) + 60) 60% 25%));
}
.collection__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.collection__count {
  position: absolute;
  left: var(--space-3);
  bottom: var(--space-3);
  padding: 3px 10px;
  border-radius: var(--radius-pill);
  background: rgb(11 27 51 / 0.75);
  color: #fff;
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  backdrop-filter: blur(4px);
}
.collection__body {
  display: grid;
  gap: 6px;
  padding: var(--space-4);
}
.collection__name {
  font-size: var(--text-lg);
}
.collection__link::after {
  content: '';
  position: absolute;
  inset: 0;
}
.collection__description {
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
}
.collection__meta {
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  color: var(--color-ink-subtle);
}
.collection__owner,
.collection__visibility {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
</style>
