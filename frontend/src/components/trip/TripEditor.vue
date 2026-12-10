<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { tripsApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { TripDetail, TripSummary } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import SelectField from '@/components/ui/SelectField.vue'
import TextArea from '@/components/ui/TextArea.vue'
import TextField from '@/components/ui/TextField.vue'
import { addDays, COMMON_CURRENCIES, today } from '@/lib/format'

const open = defineModel<boolean>('open', { required: true })
const props = withDefaults(defineProps<{ detail?: TripDetail | null }>(), { detail: null })
const emit = defineEmits<{ created: [trip: TripSummary]; updated: [detail: TripDetail] }>()

const name = ref('')
const destination = ref('')
const startDate = ref('')
const endDate = ref('')
const budget = ref('')
const currency = ref('EUR')
const notes = ref('')
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)

const currencyOptions = computed(() => {
  const list = COMMON_CURRENCIES.includes(currency.value) ? COMMON_CURRENCIES : [currency.value, ...COMMON_CURRENCIES]
  return list.map((c) => ({ value: c, label: c }))
})

/** A sensible default currency from the visitor's locale (falls back to EUR). */
function localCurrency(): string {
  const region = navigator.language.split('-')[1]?.toUpperCase()
  const map: Record<string, string> = {
    US: 'USD',
    GB: 'GBP',
    JP: 'JPY',
    AU: 'AUD',
    CA: 'CAD',
    CH: 'CHF',
    NZ: 'NZD',
    KR: 'KRW',
    SG: 'SGD'
  }
  return (region && map[region]) || 'EUR'
}

watch(open, (value) => {
  if (!value) return
  const trip = props.detail?.trip
  name.value = trip?.name ?? ''
  destination.value = trip?.destination ?? ''
  startDate.value = trip?.startDate ?? addDays(today(), 30)
  endDate.value = trip?.endDate ?? addDays(today(), 36)
  budget.value = trip?.budget != null ? String(trip.budget) : ''
  currency.value = trip?.currency ?? localCurrency()
  notes.value = props.detail?.notes ?? ''
  error.value = ''
  fieldErrors.value = {}
})

watch(startDate, (start) => {
  if (start && endDate.value && endDate.value < start) endDate.value = start
})

async function submit() {
  saving.value = true
  error.value = ''
  fieldErrors.value = {}
  const raw = String(budget.value ?? '').trim()
  const amount = raw === '' ? null : Number(raw)
  if (amount !== null && (!Number.isFinite(amount) || amount < 0)) {
    fieldErrors.value = { budget: 'Enter an amount, like 1500.' }
    saving.value = false
    return
  }
  const input = {
    name: name.value.trim(),
    destination: destination.value.trim(),
    startDate: startDate.value,
    endDate: endDate.value,
    currency: currency.value,
    notes: notes.value
  }
  try {
    if (props.detail) {
      const updated = await tripsApi.update(props.detail.trip.id, {
        ...input,
        budget: amount,
        clearBudget: amount === null
      })
      emit('updated', updated)
    } else {
      emit('created', await tripsApi.create({ ...input, budget: amount }))
    }
    open.value = false
  } catch (e) {
    const apiError = toApiError(e)
    fieldErrors.value = apiError.fieldErrors
    error.value = Object.keys(apiError.fieldErrors).length ? '' : apiError.message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <ModalDialog v-model:open="open" :title="detail ? 'Edit trip' : 'Plan a new trip'">
    <form id="trip-form" class="form" @submit.prevent="submit">
      <FormAlert v-if="error" :message="error" />
      <TextField
        v-model="name"
        label="Trip name"
        placeholder="Spring in Japan"
        :maxlength="120"
        :error="fieldErrors.name"
        required
      />
      <TextField
        v-model="destination"
        label="Destination"
        placeholder="Tokyo, Kyoto & Osaka"
        :maxlength="200"
        :error="fieldErrors.destination"
      />
      <div class="form__row">
        <TextField v-model="startDate" label="From" type="date" :error="fieldErrors.startDate" required />
        <TextField v-model="endDate" label="To" type="date" :min="startDate" :error="fieldErrors.endDate" required />
      </div>
      <div class="form__row">
        <TextField
          v-model="budget"
          label="Budget (optional)"
          type="number"
          min="0"
          step="0.01"
          placeholder="2500"
          :error="fieldErrors.budget"
        />
        <SelectField v-model="currency" label="Currency" :options="currencyOptions" :error="fieldErrors.currency" />
      </div>
      <TextArea
        v-model="notes"
        label="Notes"
        :rows="3"
        :maxlength="5000"
        placeholder="Flights, hotels, things to pack…"
        :error="fieldErrors.notes"
      />
    </form>
    <template #footer>
      <BaseButton variant="ghost" @click="open = false">Cancel</BaseButton>
      <BaseButton type="submit" form="trip-form" :loading="saving">{{ detail ? 'Save' : 'Create trip' }}</BaseButton>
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
  grid-template-columns: 1fr 1fr;
  gap: var(--space-3);
}
</style>
