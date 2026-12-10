<script setup lang="ts">
import { computed, ref } from 'vue'
import { ArrowDown, ArrowUp, Clock, MapPin, Pencil, Plus, Trash2 } from 'lucide-vue-next'
import { tripsApi } from '@/api/endpoints'
import type { ItineraryEntry, TripDetail } from '@/api/types'
import CategoryBadge from '@/components/place/CategoryBadge.vue'
import PlacePhoto from '@/components/place/PlacePhoto.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import { useToast } from '@/composables/useToast'
import { formatDayHeading, formatTime } from '@/lib/format'
import { category } from '@/lib/categories'
import PlanDialog from './PlanDialog.vue'

const props = defineProps<{ detail: TripDetail }>()
const emit = defineEmits<{ update: [detail: TripDetail] }>()
const toast = useToast()

const dialogOpen = ref(false)
const editing = ref<ItineraryEntry | null>(null)
const dialogDay = ref(0)
const busy = ref(false)

/** Day number (0 = unscheduled) → entries in order. */
const groups = computed(() => {
  const map = new Map<number, ItineraryEntry[]>()
  for (let d = 0; d <= props.detail.trip.dayCount; d++) map.set(d, [])
  for (const entry of props.detail.itinerary) map.get(entry.dayNumber ?? 0)?.push(entry)
  for (const list of map.values()) list.sort((a, b) => a.position - b.position)
  return map
})

const days = computed(() => Array.from({ length: props.detail.trip.dayCount }, (_, i) => i + 1))
const dayOptions = computed(() => [
  { value: 0, label: 'Unscheduled' },
  ...days.value.map((d) => ({ value: d, label: `Day ${d}` }))
])

function open(day: number, entry: ItineraryEntry | null = null) {
  dialogDay.value = day
  editing.value = entry
  dialogOpen.value = true
}

/** Sends the full arrangement after moving one entry to (day, index). */
async function arrange(entry: ItineraryEntry, toDay: number, toIndex: number) {
  const next = new Map([...groups.value].map(([day, list]) => [day, list.filter((e) => e.id !== entry.id)]))
  const target = next.get(toDay) ?? []
  target.splice(Math.max(0, Math.min(toIndex, target.length)), 0, entry)
  next.set(toDay, target)
  const placements = [...next].flatMap(([day, list]) =>
    list.map((e, position) => ({ id: e.id, dayNumber: day, position }))
  )
  busy.value = true
  try {
    emit('update', await tripsApi.arrange(props.detail.trip.id, placements))
  } catch (e) {
    toast.error(e)
  } finally {
    busy.value = false
  }
}

function moveWithin(entry: ItineraryEntry, day: number, delta: number) {
  const list = groups.value.get(day) ?? []
  const index = list.findIndex((e) => e.id === entry.id)
  void arrange(entry, day, index + delta)
}

function moveToDay(entry: ItineraryEntry, event: Event) {
  const day = Number((event.target as HTMLSelectElement).value)
  void arrange(entry, day, (groups.value.get(day) ?? []).length)
}

async function remove(entry: ItineraryEntry) {
  if (!window.confirm(`Remove “${entry.title}” from this trip?`)) return
  try {
    emit('update', await tripsApi.removePlan(props.detail.trip.id, entry.id))
  } catch (e) {
    toast.error(e)
  }
}
</script>

<template>
  <div class="board" :aria-busy="busy">
    <section v-for="day in [0, ...days]" :key="day" class="day" :class="{ 'day--unscheduled': day === 0 }">
      <header class="day__head">
        <h3 v-if="day === 0">Ideas &amp; unscheduled</h3>
        <h3 v-else>
          <span class="day__number">Day {{ day }}</span>
          <span class="day__date">{{ formatDayHeading(detail.trip.startDate, day) }}</span>
        </h3>
        <BaseButton variant="ghost" size="sm" @click="open(day)"><Plus :size="15" aria-hidden="true" /> Add</BaseButton>
      </header>
      <ol v-if="groups.get(day)?.length" class="day__list">
        <li
          v-for="(entry, index) in groups.get(day)"
          :key="entry.id"
          class="plan"
          :style="{ '--tint': category(entry.place?.categoryId).color }"
        >
          <PlacePhoto
            v-if="entry.place"
            :src="entry.place.photoUrl"
            :category-id="entry.place.categoryId"
            ratio="1 / 1"
            class="plan__photo"
          />
          <div class="plan__text">
            <p class="plan__top">
              <span v-if="entry.startTime" class="plan__time"
                ><Clock :size="13" aria-hidden="true" /> {{ formatTime(entry.startTime) }}</span
              >
              <CategoryBadge v-if="entry.place" :category-id="entry.place.categoryId" />
            </p>
            <RouterLink v-if="entry.place" :to="{ name: 'place', params: { id: entry.place.id } }" class="plan__title">
              {{ entry.title }}
            </RouterLink>
            <strong v-else class="plan__title">{{ entry.title }}</strong>
            <p v-if="entry.place?.address" class="plan__address">
              <MapPin :size="12" aria-hidden="true" /> {{ entry.place.address }}
            </p>
            <p v-if="entry.notes" class="plan__notes">{{ entry.notes }}</p>
            <p v-if="detail.members.length > 1 && entry.addedBy" class="subtle">Added by {{ entry.addedBy }}</p>
          </div>
          <div class="plan__tools">
            <label class="visually-hidden" :for="`move-${entry.id}`">Move to day</label>
            <select
              :id="`move-${entry.id}`"
              class="plan__move"
              :value="day"
              :disabled="busy"
              @change="moveToDay(entry, $event)"
            >
              <option v-for="o in dayOptions" :key="o.value" :value="o.value">{{ o.label }}</option>
            </select>
            <div class="plan__buttons">
              <BaseButton
                variant="ghost"
                size="sm"
                icon
                :disabled="busy || index === 0"
                @click="moveWithin(entry, day, -1)"
              >
                <ArrowUp :size="15" aria-hidden="true" /><span class="visually-hidden">Earlier</span>
              </BaseButton>
              <BaseButton
                variant="ghost"
                size="sm"
                icon
                :disabled="busy || index === (groups.get(day)?.length ?? 0) - 1"
                @click="moveWithin(entry, day, 1)"
              >
                <ArrowDown :size="15" aria-hidden="true" /><span class="visually-hidden">Later</span>
              </BaseButton>
              <BaseButton variant="ghost" size="sm" icon @click="open(day, entry)">
                <Pencil :size="15" aria-hidden="true" /><span class="visually-hidden">Edit</span>
              </BaseButton>
              <BaseButton variant="ghost" size="sm" icon @click="remove(entry)">
                <Trash2 :size="15" aria-hidden="true" /><span class="visually-hidden">Remove</span>
              </BaseButton>
            </div>
          </div>
        </li>
      </ol>
      <p v-else class="day__empty">
        {{ day === 0 ? 'Park ideas here until you know which day.' : 'Nothing planned – a free day!' }}
      </p>
    </section>

    <PlanDialog
      v-model:open="dialogOpen"
      :detail="detail"
      :entry="editing"
      :day="dialogDay"
      @saved="emit('update', $event)"
    />
  </div>
</template>

<style scoped>
.board {
  display: grid;
  gap: var(--space-4);
}
.board[aria-busy='true'] {
  opacity: 0.7;
}
.day {
  padding: var(--space-4);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.day--unscheduled {
  background: transparent;
  border: 1.5px dashed var(--color-line-strong);
  box-shadow: none;
}
.day__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  margin-bottom: var(--space-3);
}
.day__head h3 {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
  font-size: var(--text-lg);
}
.day__number {
  padding: 2px 10px;
  border-radius: var(--radius-pill);
  background: var(--color-night);
  color: var(--color-sun);
  font-size: var(--text-sm);
}
.day__date {
  color: var(--color-ink-muted);
  font-family: var(--font-sans);
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
}
.day__empty {
  color: var(--color-ink-subtle);
  font-size: var(--text-sm);
}
.day__list {
  display: grid;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  list-style: none;
}
.plan {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-3);
  border-left: 4px solid var(--tint);
  border-radius: var(--radius-md);
  background: var(--color-bg);
}
.plan__photo {
  flex: none;
  width: 64px;
  height: 64px;
  border-radius: var(--radius-sm);
}
.plan__text {
  flex: 1 1 220px;
  display: grid;
  align-content: start;
  gap: 3px;
  min-width: 0;
}
.plan__top {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}
.plan__time {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-weight: 800;
  font-size: var(--text-sm);
}
.plan__title {
  font-weight: var(--weight-bold);
}
a.plan__title:hover {
  color: var(--color-primary);
}
.plan__address {
  overflow: hidden;
  color: var(--color-ink-muted);
  font-size: var(--text-xs);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.plan__address svg {
  display: inline;
  vertical-align: -1px;
}
.plan__notes {
  font-size: var(--text-sm);
  white-space: pre-line;
}
.plan__tools {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-1);
  margin-left: auto;
}
.plan__move {
  padding: 4px 8px;
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  font-size: var(--text-xs);
  font-weight: var(--weight-bold);
}
.plan__buttons {
  display: flex;
}
</style>
