import { reactive } from 'vue'
import type { PlaceSummary } from '@/api/types'

/**
 * One "save to bucket list" dialog for the whole app (mounted in the shell),
 * so every place card can open it without carrying its own copy.
 */
export const saveFlow = reactive<{ open: boolean; place: PlaceSummary | null }>({ open: false, place: null })

export function openSaveDialog(place: PlaceSummary) {
  saveFlow.place = place
  saveFlow.open = true
}
