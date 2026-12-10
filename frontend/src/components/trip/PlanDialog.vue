<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { Search } from 'lucide-vue-next'
import { bucketApi, placesApi, tripsApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { ItineraryEntry, PlaceSummary, TripDetail } from '@/api/types'
import PlacePhoto from '@/components/place/PlacePhoto.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import SelectField from '@/components/ui/SelectField.vue'
import TextArea from '@/components/ui/TextArea.vue'
import TextField from '@/components/ui/TextField.vue'
import { formatDayHeading, formatTime } from '@/lib/format'

/** Add something to the itinerary (from the bucket list, a place search, or free text) or edit a plan. */
const open = defineModel<boolean>('open', { required: true })
const props = withDefaults(defineProps<{ detail: TripDetail; entry?: ItineraryEntry | null; day?: number }>(), {
  entry: null,
  day: 0
})
const emit = defineEmits<{ saved: [detail: TripDetail] }>()

const source = ref<'bucket' | 'place' | 'custom'>('bucket')
const filter = ref('')
const pickedItem = ref('')
const placeQuery = ref('')
const placeResults = ref<PlaceSummary[]>([])
const pickedPlace = ref('')
const searching = ref(false)
const title = ref('')
const notes = ref('')
const dayNumber = ref(0)
const startTime = ref('')
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)

const { data: items } = useQuery({
  queryKey: ['bucket', 'list', {}],
  queryFn: () => bucketApi.list(),
  enabled: computed(() => open.value && !props.entry)
})

const candidates = computed(() => {
  const q = filter.value.trim().toLowerCase()
  return (items.value ?? []).filter((i) => i.status !== 'VISITED' && (!q || i.title.toLowerCase().includes(q)))
})

const dayOptions = computed(() => [
  { value: 0, label: 'Not scheduled yet' },
  ...Array.from({ length: props.detail.trip.dayCount }, (_, i) => ({
    value: i + 1,
    label: `Day ${i + 1} · ${formatDayHeading(props.detail.trip.startDate, i + 1)}`
  }))
])

watch(open, (value) => {
  if (!value) return
  source.value = 'bucket'
  filter.value = ''
  pickedItem.value = ''
  placeQuery.value = ''
  placeResults.value = []
  pickedPlace.value = ''
  title.value = props.entry?.title ?? ''
  notes.value = props.entry?.notes ?? ''
  dayNumber.value = props.entry ? (props.entry.dayNumber ?? 0) : props.day
  startTime.value = formatTime(props.entry?.startTime ?? null)
  error.value = ''
  fieldErrors.value = {}
})

async function searchPlaces() {
  if (!placeQuery.value.trim()) return
  searching.value = true
  error.value = ''
  try {
    const q = props.detail.trip.destination ? `${placeQuery.value} ${props.detail.trip.destination}` : placeQuery.value
    placeResults.value = await placesApi.search(q.slice(0, 200))
  } catch (e) {
    error.value = toApiError(e).message
  } finally {
    searching.value = false
  }
}

async function submit() {
  error.value = ''
  fieldErrors.value = {}
  const tripId = props.detail.trip.id
  try {
    saving.value = true
    let detail: TripDetail
    if (props.entry) {
      detail = await tripsApi.updatePlan(tripId, props.entry.id, {
        title: title.value.trim() || undefined,
        notes: notes.value,
        dayNumber: dayNumber.value,
        startTime: startTime.value
      })
    } else {
      const common = {
        notes: notes.value || undefined,
        dayNumber: dayNumber.value || undefined,
        startTime: startTime.value || undefined
      }
      if (source.value === 'bucket') {
        if (!pickedItem.value) throw new Error('Choose something from your bucket list.')
        detail = await tripsApi.addPlan(tripId, { ...common, bucketListItemId: pickedItem.value })
      } else if (source.value === 'place') {
        if (!pickedPlace.value) throw new Error('Search for a place and choose one.')
        detail = await tripsApi.addPlan(tripId, { ...common, placeId: pickedPlace.value })
      } else {
        if (!title.value.trim()) throw new Error('Give the plan a title.')
        detail = await tripsApi.addPlan(tripId, { ...common, title: title.value.trim() })
      }
    }
    emit('saved', detail)
    open.value = false
  } catch (e) {
    const apiError = toApiError(e)
    fieldErrors.value = apiError.fieldErrors
    error.value = e instanceof Error && !('status' in e) ? e.message : apiError.message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <ModalDialog v-model:open="open" :title="entry ? 'Edit plan' : 'Add to the itinerary'" wide>
    <form id="plan-form" class="form" @submit.prevent="submit">
      <FormAlert v-if="error" :message="error" />
      <template v-if="!entry">
        <SegmentedControl
          v-model="source"
          label="Add from"
          :options="[
            { value: 'bucket', label: 'My bucket list' },
            { value: 'place', label: 'Find a place' },
            { value: 'custom', label: 'Something else' }
          ]"
        />
        <div v-if="source === 'bucket'" class="pick">
          <input
            v-model="filter"
            type="search"
            class="pick__search"
            placeholder="Filter your bucket list"
            aria-label="Filter"
          />
          <div v-if="candidates.length" class="pick__list" role="radiogroup" aria-label="Bucket list items">
            <label
              v-for="item in candidates"
              :key="item.id"
              class="pick__item"
              :class="{ 'pick__item--on': pickedItem === item.id }"
            >
              <input v-model="pickedItem" type="radio" name="item" :value="item.id" class="visually-hidden" />
              <PlacePhoto
                :src="item.place?.photoUrl"
                :category-id="item.categoryId"
                ratio="1 / 1"
                class="pick__thumb"
              />
              <span class="pick__text">
                <strong>{{ item.title }}</strong>
                <span class="subtle">{{ item.place?.address ?? item.notes }}</span>
              </span>
            </label>
          </div>
          <p v-else class="subtle">Nothing to add – save places to your bucket list first, or use “Find a place”.</p>
        </div>
        <div v-else-if="source === 'place'" class="pick">
          <div class="pick__bar">
            <input
              v-model="placeQuery"
              type="search"
              class="pick__search"
              :placeholder="detail.trip.destination ? `Search in ${detail.trip.destination}` : 'Search places'"
              aria-label="Search places"
              @keydown.enter.prevent="searchPlaces"
            />
            <BaseButton variant="secondary" :loading="searching" @click="searchPlaces">
              <Search :size="16" aria-hidden="true" /> Search
            </BaseButton>
          </div>
          <div v-if="placeResults.length" class="pick__list" role="radiogroup" aria-label="Places">
            <label
              v-for="place in placeResults"
              :key="place.id"
              class="pick__item"
              :class="{ 'pick__item--on': pickedPlace === place.id }"
            >
              <input v-model="pickedPlace" type="radio" name="place" :value="place.id" class="visually-hidden" />
              <PlacePhoto :src="place.photoUrl" :category-id="place.categoryId" ratio="1 / 1" class="pick__thumb" />
              <span class="pick__text">
                <strong>{{ place.name }}</strong>
                <span class="subtle">{{ place.address }}</span>
              </span>
            </label>
          </div>
        </div>
        <TextField
          v-else
          v-model="title"
          label="What's the plan?"
          placeholder="Train to Kyoto, check-in, dinner with friends…"
          :maxlength="200"
          :error="fieldErrors.title"
        />
      </template>
      <TextField v-else v-model="title" label="Title" :maxlength="200" :error="fieldErrors.title" />

      <div class="form__row">
        <SelectField v-model="dayNumber" label="Day" :options="dayOptions" :error="fieldErrors.dayNumber" />
        <TextField v-model="startTime" label="Time (optional)" type="time" :error="fieldErrors.startTime" />
      </div>
      <TextArea v-model="notes" label="Notes" :rows="3" :maxlength="2000" placeholder="Tickets, booking codes, tips…" />
    </form>
    <template #footer>
      <BaseButton variant="ghost" @click="open = false">Cancel</BaseButton>
      <BaseButton type="submit" form="plan-form" :loading="saving">{{
        entry ? 'Save' : 'Add to itinerary'
      }}</BaseButton>
    </template>
  </ModalDialog>
</template>

<style scoped>
.form {
  display: grid;
  gap: var(--space-4);
}
.form__row {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  gap: var(--space-3);
}
.pick {
  display: grid;
  gap: var(--space-2);
}
.pick__bar {
  display: flex;
  gap: var(--space-2);
}
.pick__search {
  flex: 1;
  width: 100%;
  padding: 0.65rem 1rem;
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-pill);
}
.pick__list {
  display: grid;
  gap: 6px;
  max-height: 300px;
  overflow-y: auto;
  padding: 2px;
}
.pick__item {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-2);
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-md);
  cursor: pointer;
}
.pick__item:focus-within {
  outline: 2px solid var(--color-focus);
}
.pick__item--on {
  border-color: var(--color-primary);
  background: var(--color-primary-soft);
}
.pick__thumb {
  flex: none;
  width: 44px;
  border-radius: var(--radius-sm);
}
.pick__text {
  display: grid;
  min-width: 0;
}
.pick__text .subtle {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
