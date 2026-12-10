<script setup lang="ts">
import { ref, watch } from 'vue'
import { journalApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { Review, Visit } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import StarRating from '@/components/ui/StarRating.vue'
import TextArea from '@/components/ui/TextArea.vue'

/**
 * Publish a public review (optionally based on one of your visits) or edit your existing one.
 * Reviews are the only journal content that becomes public, and only when you press publish.
 */
const open = defineModel<boolean>('open', { required: true })
const props = withDefaults(
  defineProps<{ placeId: string; placeName: string; visit?: Visit | null; review?: Review | null }>(),
  { visit: null, review: null }
)
const emit = defineEmits<{ saved: [review: Review] }>()

const rating = ref<number | null>(null)
const body = ref('')
const includePhotos = ref(true)
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)

watch(open, (value) => {
  if (!value) return
  rating.value = props.review?.rating ?? props.visit?.rating ?? null
  body.value = props.review?.body ?? props.visit?.notes ?? ''
  includePhotos.value = true
  error.value = ''
  fieldErrors.value = {}
})

async function submit() {
  if (!rating.value) {
    fieldErrors.value = { rating: 'Give a rating from 1 to 5 stars.' }
    return
  }
  saving.value = true
  error.value = ''
  fieldErrors.value = {}
  try {
    const saved = props.review
      ? await journalApi.updateReview(props.review.id, { rating: rating.value, body: body.value })
      : await journalApi.publishReview({
          placeId: props.placeId,
          visitId: props.visit?.id,
          rating: rating.value,
          body: body.value,
          visitedOn: props.visit?.visitedOn ?? null,
          includePhotos: !!props.visit && includePhotos.value
        })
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
    :title="review ? 'Edit your review' : 'Write a public review'"
    :description="`Of ${placeName}. Reviews appear on the place page, in Community and on your profile.`"
  >
    <form id="review-form" class="form" @submit.prevent="submit">
      <FormAlert v-if="error" :message="error" />
      <div class="form__rating">
        <span class="form__label">Your rating</span>
        <StarRating v-model="rating" label="Your rating" />
        <p v-if="fieldErrors.rating" class="form__error">{{ fieldErrors.rating }}</p>
      </div>
      <TextArea
        v-model="body"
        label="Your review"
        :rows="6"
        :maxlength="5000"
        placeholder="What was it like? What should other travellers know?"
        :error="fieldErrors.body"
      />
      <label v-if="visit && visit.photos.length && !review" class="form__check">
        <input v-model="includePhotos" type="checkbox" />
        Include {{ visit.photos.length }} photo{{ visit.photos.length > 1 ? 's' : '' }} from this visit
      </label>
    </form>
    <template #footer>
      <BaseButton variant="ghost" @click="open = false">Cancel</BaseButton>
      <BaseButton type="submit" form="review-form" :loading="saving">{{ review ? 'Save' : 'Publish' }}</BaseButton>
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
.form__error {
  color: var(--color-danger);
  font-size: var(--text-xs);
  font-weight: var(--weight-semibold);
}
.form__check {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
.form__check input {
  width: 18px;
  height: 18px;
  accent-color: var(--color-primary);
}
</style>
