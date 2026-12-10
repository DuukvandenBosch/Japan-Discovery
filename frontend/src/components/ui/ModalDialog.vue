<script setup lang="ts">
import { nextTick, onBeforeUnmount, ref, useId, watch } from 'vue'
import { X } from 'lucide-vue-next'

const open = defineModel<boolean>('open', { required: true })

withDefaults(defineProps<{ title: string; description?: string; wide?: boolean }>(), {
  description: undefined,
  wide: false
})

const dialog = ref<HTMLDialogElement | null>(null)
const titleId = useId()

watch(
  open,
  async (value) => {
    await nextTick()
    const el = dialog.value
    if (!el) return
    if (value && !el.open) {
      if (typeof el.showModal === 'function') el.showModal()
      else el.setAttribute('open', '')
    } else if (!value && el.open) {
      if (typeof el.close === 'function') el.close()
      else el.removeAttribute('open')
    }
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  if (dialog.value?.open && typeof dialog.value.close === 'function') dialog.value.close()
})

function onBackdrop(event: MouseEvent) {
  if (event.target === dialog.value) open.value = false
}
</script>

<template>
  <dialog
    ref="dialog"
    class="modal"
    :class="{ 'modal--wide': wide }"
    :aria-labelledby="titleId"
    @close="open = false"
    @click="onBackdrop"
  >
    <div v-if="open" class="modal__panel">
      <header class="modal__header">
        <div>
          <h2 :id="titleId" class="modal__title">{{ title }}</h2>
          <p v-if="description" class="modal__description">{{ description }}</p>
        </div>
        <button type="button" class="modal__close" @click="open = false">
          <X :size="20" aria-hidden="true" />
          <span class="visually-hidden">Close</span>
        </button>
      </header>
      <div class="modal__body">
        <slot />
      </div>
      <footer v-if="$slots.footer" class="modal__footer">
        <slot name="footer" />
      </footer>
    </div>
  </dialog>
</template>

<style scoped>
.modal {
  width: min(560px, calc(100vw - 24px));
  max-height: calc(100dvh - 24px);
  padding: 0;
  border: 0;
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  color: var(--color-ink);
  box-shadow: var(--shadow-lg);
  overflow: hidden;
}
.modal--wide {
  width: min(820px, calc(100vw - 24px));
}
.modal[open] {
  display: flex;
  animation: pop var(--duration) var(--ease);
}
.modal::backdrop {
  background: rgb(11 27 51 / 0.55);
  backdrop-filter: blur(3px);
}
.modal__panel {
  display: flex;
  flex-direction: column;
  width: 100%;
  max-height: calc(100dvh - 24px);
}
.modal__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-5) var(--space-5) var(--space-3);
}
.modal__title {
  font-size: var(--text-xl);
}
.modal__description {
  margin-top: var(--space-1);
  color: var(--color-ink-muted);
  font-size: var(--text-sm);
}
.modal__close {
  flex: none;
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border: 0;
  border-radius: 50%;
  background: var(--color-surface-2);
  cursor: pointer;
}
.modal__close:hover {
  background: var(--color-line);
}
.modal__body {
  padding: var(--space-2) var(--space-5) var(--space-5);
  overflow-y: auto;
}
.modal__footer {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: var(--space-2);
  padding: var(--space-4) var(--space-5);
  border-top: 1px solid var(--color-line);
  background: var(--color-bg);
}
@keyframes pop {
  from {
    opacity: 0;
    transform: translateY(12px) scale(0.98);
  }
}
@media (max-width: 600px) {
  .modal {
    margin: auto 0 0;
    width: 100vw;
    max-width: 100vw;
    border-radius: var(--radius-lg) var(--radius-lg) 0 0;
  }
}
</style>
