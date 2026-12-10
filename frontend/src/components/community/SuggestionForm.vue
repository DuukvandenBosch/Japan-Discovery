<script setup lang="ts">
import { computed, ref } from 'vue'
import { LocateFixed } from 'lucide-vue-next'
import { communityApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { Suggestion } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import SelectField from '@/components/ui/SelectField.vue'
import TextArea from '@/components/ui/TextArea.vue'
import TextField from '@/components/ui/TextField.vue'
import { useGeolocation } from '@/composables/useGeolocation'
import { CATEGORIES } from '@/lib/categories'

const emit = defineEmits<{ created: [suggestion: Suggestion] }>()
const geo = useGeolocation()

const name = ref('')
const description = ref('')
const categoryId = ref(0)
const address = ref('')
const coords = ref<{ lat: number; lng: number } | null>(null)
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)

const categoryOptions = computed(() => [
  { value: 0, label: 'Choose a category' },
  ...CATEGORIES.map((c) => ({ value: c.id, label: c.label }))
])

async function useLocation() {
  const position = await geo.locate()
  if (position) coords.value = position
}

async function submit() {
  error.value = ''
  fieldErrors.value = {}
  if (!categoryId.value) {
    fieldErrors.value = { categoryId: 'Choose a category.' }
    return
  }
  saving.value = true
  try {
    const created = await communityApi.suggest({
      name: name.value.trim(),
      description: description.value,
      categoryId: categoryId.value,
      address: address.value.trim(),
      lat: coords.value?.lat ?? null,
      lng: coords.value?.lng ?? null
    })
    name.value = ''
    description.value = ''
    categoryId.value = 0
    address.value = ''
    coords.value = null
    emit('created', created)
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
  <form class="form" @submit.prevent="submit">
    <h3>Suggest a place</h3>
    <p class="subtle">Know a hidden gem that's missing? Tell other travellers about it.</p>
    <FormAlert v-if="error" :message="error" />
    <FormAlert v-if="geo.error.value" :message="geo.error.value" tone="info" />
    <TextField v-model="name" label="Name" :maxlength="200" :error="fieldErrors.name" required />
    <SelectField v-model="categoryId" label="Category" :options="categoryOptions" :error="fieldErrors.categoryId" />
    <TextField v-model="address" label="Address or area" :maxlength="500" :error="fieldErrors.address" />
    <div class="form__location">
      <BaseButton variant="secondary" size="sm" :loading="geo.locating.value" @click="useLocation">
        <LocateFixed :size="15" aria-hidden="true" /> {{ coords ? 'Location added' : "I'm here now" }}
      </BaseButton>
      <button v-if="coords" type="button" class="form__clear" @click="coords = null">Remove location</button>
    </div>
    <TextArea v-model="description" label="Why go?" :rows="3" :maxlength="2000" :error="fieldErrors.description" />
    <BaseButton type="submit" :loading="saving" block>Share suggestion</BaseButton>
  </form>
</template>

<style scoped>
.form {
  display: grid;
  gap: var(--space-3);
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
}
.form h3 {
  font-size: var(--text-xl);
}
.form__location {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}
.form__clear {
  border: 0;
  background: none;
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
  text-decoration: underline;
  cursor: pointer;
}
</style>
