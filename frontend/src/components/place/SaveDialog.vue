<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRouter } from 'vue-router'
import { bucketApi, collectionsApi } from '@/api/endpoints'
import { toApiError } from '@/api/http'
import type { ItemStatus } from '@/api/types'
import TagInput from '@/components/bucket/TagInput.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import FormAlert from '@/components/ui/FormAlert.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import SegmentedControl from '@/components/ui/SegmentedControl.vue'
import SelectField from '@/components/ui/SelectField.vue'
import TextArea from '@/components/ui/TextArea.vue'
import { saveFlow } from '@/composables/useSaveFlow'
import { useToast } from '@/composables/useToast'
import { PRIORITY_LABELS, STATUS_LABELS } from '@/lib/format'
import { refreshPersonalData } from '@/lib/queries'
import PlacePhoto from './PlacePhoto.vue'

const client = useQueryClient()
const toast = useToast()
const router = useRouter()

const open = computed({
  get: () => saveFlow.open,
  set: (value: boolean) => (saveFlow.open = value)
})

const status = ref<ItemStatus>('WANT')
const priority = ref(2)
const notes = ref('')
const tags = ref<string[]>([])
const collectionId = ref('')
const error = ref('')
const saving = ref(false)

const { data: collections } = useQuery({
  queryKey: ['collections', 'mine'],
  queryFn: collectionsApi.mine,
  enabled: open
})
const { data: tagCounts } = useQuery({ queryKey: ['bucket', 'tags'], queryFn: bucketApi.tags, enabled: open })

const collectionOptions = computed(() => [
  { value: '', label: 'No collection' },
  ...(collections.value ?? []).map((c) => ({ value: c.id, label: c.name }))
])

watch(open, (value) => {
  if (!value) return
  status.value = 'WANT'
  priority.value = 2
  notes.value = ''
  tags.value = []
  collectionId.value = ''
  error.value = ''
})

async function save() {
  const place = saveFlow.place
  if (!place) return
  saving.value = true
  error.value = ''
  try {
    const item = await bucketApi.create({
      placeId: place.id,
      status: status.value,
      priority: priority.value,
      notes: notes.value,
      tags: tags.value
    })
    if (collectionId.value) await collectionsApi.addItem(collectionId.value, item.id)
    await refreshPersonalData(client)
    open.value = false
    toast.success(`${place.name} is on your bucket list`)
    if (status.value === 'VISITED') await router.push({ name: 'bucket-item', params: { id: item.id } })
  } catch (e) {
    error.value = toApiError(e).message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <ModalDialog v-model:open="open" title="Save to your bucket list">
    <form v-if="saveFlow.place" id="save-form" class="save" @submit.prevent="save">
      <div class="save__place">
        <PlacePhoto
          :src="saveFlow.place.photoUrl"
          :category-id="saveFlow.place.categoryId"
          ratio="1 / 1"
          class="save__thumb"
        />
        <div>
          <p class="save__name">{{ saveFlow.place.name }}</p>
          <p class="subtle">{{ saveFlow.place.address }}</p>
        </div>
      </div>
      <FormAlert v-if="error" :message="error" />
      <div class="save__group">
        <span class="save__label">Status</span>
        <SegmentedControl
          v-model="status"
          label="Status"
          :options="(['WANT', 'PLANNED', 'VISITED'] as const).map((s) => ({ value: s, label: STATUS_LABELS[s] }))"
        />
      </div>
      <div class="save__group">
        <span class="save__label">How much do you want to go?</span>
        <SegmentedControl
          v-model="priority"
          label="Priority"
          :options="[1, 2, 3].map((p) => ({ value: p, label: PRIORITY_LABELS[p] ?? '' }))"
        />
      </div>
      <TextArea v-model="notes" label="Notes" :rows="3" placeholder="Why do you want to go? Tips, opening hours…" />
      <TagInput v-model="tags" :suggestions="(tagCounts ?? []).map((t) => t.name)" />
      <SelectField
        v-if="collections?.length"
        v-model="collectionId"
        label="Add to a collection"
        :options="collectionOptions"
      />
    </form>
    <template #footer>
      <BaseButton variant="ghost" @click="open = false">Cancel</BaseButton>
      <BaseButton type="submit" form="save-form" :loading="saving">Save place</BaseButton>
    </template>
  </ModalDialog>
</template>

<style scoped>
.save {
  display: grid;
  gap: var(--space-4);
}
.save__place {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: var(--color-surface-2);
}
.save__thumb {
  flex: none;
  width: 56px;
  border-radius: var(--radius-sm);
}
.save__name {
  font-weight: var(--weight-bold);
}
.save__group {
  display: grid;
  gap: 6px;
  justify-items: start;
}
.save__label {
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
</style>
