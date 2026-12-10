<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { bucketApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { BucketItem, ItemStatus } from '@/api/types'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import SelectField from '@/components/ui/SelectField.vue'
import TextArea from '@/components/ui/TextArea.vue'
import TextField from '@/components/ui/TextField.vue'
import { CATEGORIES } from '@/lib/categories'
import { PRIORITY_LABELS, STATUS_LABELS } from '@/lib/format'
import TagInput from './TagInput.vue'

/** Creates a free-text bucket-list item (no place yet) or edits an existing item. */
const open = defineModel<boolean>('open', { required: true })
const props = withDefaults(defineProps<{ item?: BucketItem | null }>(), { item: null })
const emit = defineEmits<{ saved: [item: BucketItem] }>()

const title = ref('')
const notes = ref('')
const categoryId = ref(0)
const priority = ref(2)
const status = ref<ItemStatus>('WANT')
const tags = ref<string[]>([])
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const saving = ref(false)

const { data: tagCounts } = useQuery({ queryKey: ['bucket', 'tags'], queryFn: bucketApi.tags, enabled: open })

const categoryOptions = computed(() => [
  { value: 0, label: 'Choose a category' },
  ...CATEGORIES.map((c) => ({ value: c.id, label: c.label }))
])
const statusOptions = (['WANT', 'PLANNED', 'VISITED'] as const).map((s) => ({ value: s, label: STATUS_LABELS[s] }))
const priorityOptions = [1, 2, 3].map((p) => ({ value: p, label: PRIORITY_LABELS[p] ?? '' }))

watch(open, (value) => {
  if (!value) return
  title.value = props.item?.title ?? ''
  notes.value = props.item?.notes ?? ''
  categoryId.value = props.item?.categoryId ?? 0
  priority.value = props.item?.priority ?? 2
  status.value = props.item?.status ?? 'WANT'
  tags.value = [...(props.item?.tags ?? [])]
  error.value = ''
  fieldErrors.value = {}
})

async function submit() {
  if (!title.value.trim()) {
    fieldErrors.value = { title: 'Give it a name.' }
    return
  }
  saving.value = true
  error.value = ''
  fieldErrors.value = {}
  const input = {
    title: title.value.trim(),
    notes: notes.value,
    categoryId: categoryId.value || undefined,
    priority: priority.value,
    status: status.value,
    tags: tags.value
  }
  try {
    const saved = props.item ? await bucketApi.update(props.item.id, input) : await bucketApi.create(input)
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
    :title="item ? 'Edit item' : 'Add your own idea'"
    :description="
      item ? undefined : 'For things that aren’t a single place – a sunrise hike, a cooking class, a local festival.'
    "
  >
    <form id="item-form" class="form" @submit.prevent="submit">
      <FormAlert v-if="error" :message="error" />
      <TextField
        v-model="title"
        label="What do you want to do?"
        placeholder="Watch the sunrise from a mountain hut"
        :maxlength="200"
        :error="fieldErrors.title"
        required
      />
      <SelectField v-model="categoryId" label="Category" :options="categoryOptions" :error="fieldErrors.categoryId" />
      <div class="form__group">
        <span class="form__label">Status</span>
        <SegmentedControl v-model="status" label="Status" :options="statusOptions" />
      </div>
      <div class="form__group">
        <span class="form__label">Priority</span>
        <SegmentedControl v-model="priority" label="Priority" :options="priorityOptions" />
      </div>
      <TextArea v-model="notes" label="Notes" :rows="4" :maxlength="5000" :error="fieldErrors.notes" />
      <TagInput v-model="tags" :suggestions="(tagCounts ?? []).map((t) => t.name)" />
    </form>
    <template #footer>
      <BaseButton variant="ghost" @click="open = false">Cancel</BaseButton>
      <BaseButton type="submit" form="item-form" :loading="saving">{{
        item ? 'Save changes' : 'Add to bucket list'
      }}</BaseButton>
    </template>
  </ModalDialog>
</template>

<style scoped>
.form {
  display: grid;
  gap: var(--space-4);
}
.form__group {
  display: grid;
  gap: 6px;
  justify-items: start;
}
.form__label {
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
</style>
