<script setup lang="ts">
import { ref } from 'vue'
import { ImagePlus, Megaphone, Pencil, Trash2, X } from 'lucide-vue-next'
import { journalApi } from '@/api/endpoints'
import type { Photo, Visit } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import StarRating from '@/components/ui/StarRating.vue'
import { useToast } from '@/composables/useToast'
import { formatDate } from '@/lib/format'

const MAX_PHOTOS = 12
const MAX_BYTES = 10 * 1024 * 1024

const props = defineProps<{ visit: Visit; canReview: boolean; placeId: string | null }>()
const emit = defineEmits<{ edit: []; remove: []; review: []; changed: [] }>()

const toast = useToast()
const uploading = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)

async function upload(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  input.value = ''
  if (!files.length) return
  const room = MAX_PHOTOS - props.visit.photos.length
  if (files.length > room) toast.info(`A visit can have ${MAX_PHOTOS} photos; only the first ${room} will be added.`)
  uploading.value = true
  try {
    for (const file of files.slice(0, Math.max(room, 0))) {
      if (file.size > MAX_BYTES) {
        toast.error(`${file.name} is larger than 10 MB.`)
        continue
      }
      await journalApi.uploadPhoto(props.visit.id, file)
    }
  } catch (e) {
    toast.error(e)
  } finally {
    uploading.value = false
    emit('changed')
  }
}

async function removePhoto(photo: Photo) {
  if (!window.confirm('Delete this photo?')) return
  try {
    await journalApi.removePhoto(photo.id)
    emit('changed')
  } catch (e) {
    toast.error(e)
  }
}
</script>

<template>
  <article class="visit">
    <div class="visit__dot" aria-hidden="true" />
    <header class="visit__head">
      <div>
        <h3 class="visit__date">{{ formatDate(visit.visitedOn, 'long') }}</h3>
        <StarRating v-if="visit.rating" :model-value="visit.rating" readonly :size="15" />
      </div>
      <div class="visit__actions">
        <BaseButton variant="ghost" size="sm" icon @click="$emit('edit')">
          <Pencil :size="15" aria-hidden="true" /><span class="visually-hidden">Edit visit</span>
        </BaseButton>
        <BaseButton variant="ghost" size="sm" icon @click="$emit('remove')">
          <Trash2 :size="15" aria-hidden="true" /><span class="visually-hidden">Delete visit</span>
        </BaseButton>
      </div>
    </header>
    <p v-if="visit.notes" class="visit__notes">{{ visit.notes }}</p>
    <p v-else class="subtle">No notes for this visit.</p>

    <ul v-if="visit.photos.length" class="visit__photos">
      <li v-for="photo in visit.photos" :key="photo.id">
        <a :href="photo.url" target="_blank" rel="noopener"
          ><img :src="photo.url" alt="Visit photo" loading="lazy"
        /></a>
        <button type="button" class="visit__remove" @click="removePhoto(photo)">
          <X :size="14" aria-hidden="true" /><span class="visually-hidden">Delete photo</span>
        </button>
      </li>
    </ul>

    <footer class="visit__foot">
      <input
        ref="fileInput"
        type="file"
        accept="image/jpeg,image/png,image/webp"
        multiple
        class="visually-hidden"
        tabindex="-1"
        @change="upload"
      />
      <BaseButton
        v-if="visit.photos.length < MAX_PHOTOS"
        variant="secondary"
        size="sm"
        :loading="uploading"
        @click="fileInput?.click()"
      >
        <ImagePlus :size="15" aria-hidden="true" /> Add photos
      </BaseButton>
      <BaseButton
        v-if="visit.reviewId && placeId"
        variant="ghost"
        size="sm"
        :to="{ name: 'place', params: { id: placeId } }"
      >
        <Megaphone :size="15" aria-hidden="true" /> Published as review
      </BaseButton>
      <BaseButton v-else-if="canReview" variant="secondary" size="sm" @click="$emit('review')">
        <Megaphone :size="15" aria-hidden="true" /> Publish as review
      </BaseButton>
    </footer>
  </article>
</template>

<style scoped>
.visit {
  position: relative;
  display: grid;
  gap: var(--space-3);
  margin-left: var(--space-5);
  padding: var(--space-4) var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.visit__dot {
  position: absolute;
  left: calc(-1 * var(--space-5) - 7px);
  top: var(--space-5);
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: var(--color-primary);
  box-shadow: 0 0 0 4px var(--color-primary-soft);
}
.visit__head {
  display: flex;
  justify-content: space-between;
  gap: var(--space-3);
}
.visit__date {
  font-size: var(--text-lg);
}
.visit__actions {
  display: flex;
}
.visit__notes {
  white-space: pre-line;
}
.visit__photos {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(96px, 1fr));
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  list-style: none;
}
.visit__photos li {
  position: relative;
}
.visit__photos img {
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
  border-radius: var(--radius-sm);
}
.visit__remove {
  position: absolute;
  top: 4px;
  right: 4px;
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border: 0;
  border-radius: 50%;
  background: rgb(11 27 51 / 0.7);
  color: #fff;
  cursor: pointer;
  opacity: 0;
  transition: opacity var(--duration) var(--ease);
}
.visit__photos li:hover .visit__remove,
.visit__remove:focus-visible {
  opacity: 1;
}
@media (hover: none) {
  .visit__remove {
    opacity: 1;
  }
}
.visit__foot {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
</style>
