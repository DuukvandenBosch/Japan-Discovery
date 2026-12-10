<script setup lang="ts">
import { ref, watch } from 'vue'
import { collectionsApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { CollectionSummary, Visibility } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import TextArea from '@/components/ui/TextArea.vue'
import TextField from '@/components/ui/TextField.vue'
import { VISIBILITY_LABELS } from '@/lib/format'

const open = defineModel<boolean>('open', { required: true })
const props = withDefaults(defineProps<{ collection?: CollectionSummary | null }>(), { collection: null })
const emit = defineEmits<{ saved: [collection: CollectionSummary] }>()

const name = ref('')
const description = ref('')
const coverUrl = ref('')
const visibility = ref<Visibility>('PRIVATE')
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)

watch(open, (value) => {
  if (!value) return
  name.value = props.collection?.name ?? ''
  description.value = props.collection?.description ?? ''
  // Only show a cover the user chose (the summary falls back to a place photo otherwise).
  coverUrl.value = props.collection?.coverUrl?.startsWith('https://') ? props.collection.coverUrl : ''
  visibility.value = props.collection?.visibility ?? 'PRIVATE'
  error.value = ''
  fieldErrors.value = {}
})

async function submit() {
  saving.value = true
  error.value = ''
  fieldErrors.value = {}
  const input = {
    name: name.value.trim(),
    description: description.value,
    coverUrl: coverUrl.value.trim(),
    visibility: visibility.value
  }
  try {
    const saved = props.collection
      ? await collectionsApi.update(props.collection.id, input)
      : await collectionsApi.create(input)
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
  <ModalDialog v-model:open="open" :title="collection ? 'Edit collection' : 'New collection'">
    <form id="collection-form" class="form" @submit.prevent="submit">
      <FormAlert v-if="error" :message="error" />
      <TextField
        v-model="name"
        label="Name"
        placeholder="Best ramen in Tokyo"
        :maxlength="120"
        :error="fieldErrors.name"
        required
      />
      <TextArea
        v-model="description"
        label="Description"
        :rows="3"
        :maxlength="2000"
        :error="fieldErrors.description"
      />
      <TextField
        v-model="coverUrl"
        label="Cover image link (optional)"
        type="url"
        placeholder="https://…"
        hint="Leave empty to use a photo from the first place."
        :error="fieldErrors.coverUrl"
      />
      <fieldset class="visibility">
        <legend>Who can see it?</legend>
        <label
          v-for="(info, key) in VISIBILITY_LABELS"
          :key="key"
          class="option"
          :class="{ 'option--on': visibility === key }"
        >
          <input v-model="visibility" type="radio" name="visibility" :value="key" />
          <span>
            <strong>{{ info.label }}</strong>
            <span class="subtle">{{ info.hint }}</span>
          </span>
        </label>
      </fieldset>
    </form>
    <template #footer>
      <BaseButton variant="ghost" @click="open = false">Cancel</BaseButton>
      <BaseButton type="submit" form="collection-form" :loading="saving">{{
        collection ? 'Save' : 'Create'
      }}</BaseButton>
    </template>
  </ModalDialog>
</template>

<style scoped>
.form {
  display: grid;
  gap: var(--space-4);
}
.visibility {
  display: grid;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  border: 0;
}
.visibility legend {
  margin-bottom: 6px;
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
.option {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-md);
  cursor: pointer;
}
.option > span {
  display: grid;
}
.option--on {
  border-color: var(--color-primary);
  background: var(--color-primary-soft);
}
.option input {
  margin-top: 4px;
  accent-color: var(--color-primary);
}
</style>
