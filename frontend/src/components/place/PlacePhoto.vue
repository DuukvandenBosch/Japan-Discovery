<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { category } from '@/lib/categories'

const props = withDefaults(
  defineProps<{
    src: string | null | undefined
    categoryId: number | null | undefined
    alt?: string
    /** CSS aspect-ratio, e.g. "4 / 3"; "auto" fills the parent. */
    ratio?: string
  }>(),
  { alt: '', ratio: '4 / 3' }
)

const failed = ref(false)
watch(
  () => props.src,
  () => (failed.value = false)
)

const info = computed(() => category(props.categoryId))
const showImage = computed(() => !!props.src && !failed.value)
</script>

<template>
  <div class="photo" :style="{ aspectRatio: ratio === 'auto' ? undefined : ratio, '--tint': info.color }">
    <img v-if="showImage" :src="src ?? undefined" :alt="alt" loading="lazy" decoding="async" @error="failed = true" />
    <div v-else class="photo__fallback" aria-hidden="true">
      <component :is="info.icon" :size="40" :stroke-width="1.5" />
    </div>
    <slot />
  </div>
</template>

<style scoped>
.photo {
  position: relative;
  overflow: hidden;
  background: var(--color-surface-2);
}
.photo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 500ms var(--ease);
}
.photo__fallback {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: rgb(255 255 255 / 0.9);
  background:
    radial-gradient(circle at 80% 15%, rgb(255 255 255 / 0.28), transparent 40%),
    repeating-linear-gradient(135deg, rgb(255 255 255 / 0.06) 0 12px, transparent 12px 24px),
    linear-gradient(150deg, var(--tint), color-mix(in srgb, var(--tint) 55%, #0b1b33));
}
</style>
