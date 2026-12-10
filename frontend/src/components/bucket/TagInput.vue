<script setup lang="ts">
import { ref, useId } from 'vue'
import { X } from 'lucide-vue-next'

const model = defineModel<string[]>({ required: true })
withDefaults(defineProps<{ label?: string; suggestions?: string[] }>(), {
  label: 'Tags',
  suggestions: () => []
})

const id = useId()
const draft = ref('')

function add(raw: string) {
  const tag = raw.trim().replace(/^#/, '').slice(0, 40)
  if (!tag || model.value.length >= 20) return
  if (!model.value.some((t) => t.toLowerCase() === tag.toLowerCase())) model.value = [...model.value, tag]
}

function commit() {
  draft.value.split(',').forEach(add)
  draft.value = ''
}

function remove(tag: string) {
  model.value = model.value.filter((t) => t !== tag)
}

function onKey(event: KeyboardEvent) {
  if (event.key === 'Enter' || event.key === ',') {
    event.preventDefault()
    commit()
  } else if (event.key === 'Backspace' && !draft.value && model.value.length) {
    model.value = model.value.slice(0, -1)
  }
}
</script>

<template>
  <div class="tags">
    <label :for="id" class="tags__label">{{ label }}</label>
    <div class="tags__box">
      <span v-for="tag in model" :key="tag" class="tag">
        #{{ tag }}
        <button type="button" class="tag__remove" @click="remove(tag)">
          <X :size="12" aria-hidden="true" />
          <span class="visually-hidden">Remove {{ tag }}</span>
        </button>
      </span>
      <input
        :id="id"
        v-model="draft"
        class="tags__input"
        :list="`${id}-list`"
        placeholder="Add a tag and press Enter"
        @keydown="onKey"
        @blur="commit"
      />
      <datalist :id="`${id}-list`">
        <option v-for="s in suggestions" :key="s" :value="s" />
      </datalist>
    </div>
  </div>
</template>

<style scoped>
.tags {
  display: grid;
  gap: 6px;
}
.tags__label {
  font-size: var(--text-sm);
  font-weight: var(--weight-semibold);
}
.tags__box {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-height: 46px;
  padding: 6px 8px;
  border: 1.5px solid var(--color-line);
  border-radius: var(--radius-sm);
  background: var(--color-surface);
}
.tags__box:focus-within {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 4px rgb(14 143 134 / 0.15);
}
.tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 4px 3px 10px;
  border-radius: var(--radius-pill);
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  font-size: var(--text-sm);
  font-weight: var(--weight-bold);
}
.tag__remove {
  display: grid;
  place-items: center;
  width: 20px;
  height: 20px;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: inherit;
  cursor: pointer;
}
.tag__remove:hover {
  background: rgb(14 143 134 / 0.15);
}
.tags__input {
  flex: 1;
  min-width: 140px;
  border: 0;
  outline: none;
  background: transparent;
}
</style>
