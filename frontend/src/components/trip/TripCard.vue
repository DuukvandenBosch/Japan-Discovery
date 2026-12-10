<script setup lang="ts">
import { computed, ref } from 'vue'
import { CalendarDays, MapPin, Users } from 'lucide-vue-next'
import type { TripSummary } from '@/api/types'
import { daysUntil, formatDateRange } from '@/lib/format'

const props = defineProps<{ trip: TripSummary }>()
const failed = ref(false)

const countdown = computed(() => {
  const start = daysUntil(props.trip.startDate)
  const end = daysUntil(props.trip.endDate)
  if (start > 1) return { label: `In ${start} days`, tone: 'soon' }
  if (start === 1) return { label: 'Tomorrow', tone: 'soon' }
  if (end >= 0) return { label: 'Happening now', tone: 'now' }
  return { label: 'Past trip', tone: 'past' }
})
</script>

<template>
  <article class="trip">
    <div class="trip__cover">
      <img v-if="trip.coverUrl && !failed" :src="trip.coverUrl" alt="" loading="lazy" @error="failed = true" />
      <span class="trip__countdown" :class="`trip__countdown--${countdown.tone}`">{{ countdown.label }}</span>
    </div>
    <div class="trip__body">
      <h3 class="trip__name">
        <RouterLink :to="{ name: 'trip', params: { id: trip.id } }" class="trip__link">{{ trip.name }}</RouterLink>
      </h3>
      <p v-if="trip.destination" class="trip__line"><MapPin :size="14" aria-hidden="true" /> {{ trip.destination }}</p>
      <p class="trip__line">
        <CalendarDays :size="14" aria-hidden="true" /> {{ formatDateRange(trip.startDate, trip.endDate) }} ·
        {{ trip.dayCount }} {{ trip.dayCount === 1 ? 'day' : 'days' }}
      </p>
      <p class="trip__foot">
        <span>{{ trip.itemCount }} planned</span>
        <span v-if="trip.memberCount > 1"><Users :size="13" aria-hidden="true" /> {{ trip.memberCount }}</span>
        <span v-if="trip.role === 'EDITOR'" class="trip__shared">Shared with you</span>
      </p>
    </div>
  </article>
</template>

<style scoped>
.trip {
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
.trip:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md);
}
.trip__cover {
  position: relative;
  aspect-ratio: 16 / 9;
  background:
    radial-gradient(circle at 78% 30%, var(--color-sun) 0 34px, transparent 35px),
    linear-gradient(180deg, #5eead4 0%, var(--color-primary) 60%, var(--color-night) 100%);
}
.trip__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.trip__countdown {
  position: absolute;
  top: var(--space-3);
  left: var(--space-3);
  padding: 4px 11px;
  border-radius: var(--radius-pill);
  font-size: var(--text-xs);
  font-weight: 800;
  background: var(--color-surface);
}
.trip__countdown--soon {
  background: var(--color-sun);
}
.trip__countdown--now {
  background: var(--color-primary);
  color: #fff;
}
.trip__countdown--past {
  background: rgb(255 255 255 / 0.85);
  color: var(--color-ink-muted);
}
.trip__body {
  display: grid;
  gap: 4px;
  padding: var(--space-4);
}
.trip__name {
  font-size: var(--text-lg);
}
.trip__link::after {
  content: '';
  position: absolute;
  inset: 0;
}
.trip__line {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
}
.trip__foot {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  margin-top: var(--space-2);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
  color: var(--color-ink-subtle);
}
.trip__foot span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.trip__shared {
  color: var(--color-primary);
}
</style>
