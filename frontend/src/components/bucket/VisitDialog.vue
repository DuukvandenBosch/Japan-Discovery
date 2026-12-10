<script setup lang="ts">
import { ref, watch } from 'vue'
import { journalApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { Visit } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import StarRating from '@/components/ui/StarRating.vue'
import TextArea from '@/components/ui/TextArea.vue'
import TextField from '@/components/ui/TextField.vue'
import { today } from '@/lib/format'

/** Log a visit (a private journal entry) or edit one. */
const open = defineModel<boolean>('open', { required: true })
const props = withDefaults(defineProps<{ itemId: string; visit?: Visit | null }>(), { visit: null })
const emit = defineEmits<{ saved: [visit: Visit] }>()

const visitedOn = ref(today())
const rating = ref<number | null>(null)
const notes = ref('')
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)

watch(open, (value) => {
  if (!value) return
  visitedOn.value = props.visit?.visitedOn ?? today()
  rating.value = props.visit?.rating ?? null
  notes.value = props.visit?.notes ?? ''
  error.value = ''
  fieldErrors.value = {}
})

async function submit() {
  saving.value = true
  error.value = ''
  fieldErrors.value = {}
  const input = { visitedOn: visitedOn.value, rating: rating.value, notes: notes.value }
  try {
    const saved = props.visit
      ? await journalApi.updateVisit(props.visit.id, input)
      : await journalApi.addVisit(props.itemId, input)
    emit('saved', saved)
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
  <ModalDialog
    v-model:open="open"
    :title="visit ? 'Edit visit' : 'Log a visit'"
    description="Your journal is private. You can turn a visit into a public review later."
  >
    <form id="visit-form" class="form" @submit.prevent="submit">
      <FormAlert v-if="error" :message="error" />
      <TextField
        v-model="visitedOn"
        label="When did you go?"
        type="date"
        :max="today()"
        :error="fieldErrors.visitedOn"
      />
      <div class="form__rating">
        <span class="form__label">How was it? <span class="subtle">(optional)</span></span>
        <StarRating v-model="rating" label="How was it?" />
      </div>
      <TextArea
        v-model="notes"
        label="Journal"
        :rows="6"
        :maxlength="10000"
        placeholder="What did you do, eat, see? Who were you with?"
        :error="fieldErrors.notes"
      />
    </form>
    <template #footer>
      <BaseButton variant="ghost" @click="open = false">Cancel</BaseButton>
      <BaseButton type="submit" form="visit-form" :loading="saving">{{ visit ? 'Save' : 'Log visit' }}</BaseButton>
    </template>
  </ModalDialog>
</template>

<style scoped>
.form {
  display: grid;
  gap: var(--space-4);
}
.form__rating {
  display: grid;
  gap: 4px;
  justify-items: start;
}
.form__label {
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
</style>
