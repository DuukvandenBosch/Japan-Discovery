import type { Component } from 'vue'
import { CircleDot, Landmark, PartyPopper, ShoppingBag, Ticket, Trees, UtensilsCrossed } from 'lucide-vue-next'

export interface CategoryInfo {
  id: number
  slug: string
  label: string
  /** CSS colour value (a token), used for chips, photo fallbacks and map pins. */
  color: string
  icon: Component
}

/** Mirrors the backend's seeded categories (V2__domain.sql). */
export const CATEGORIES: readonly CategoryInfo[] = [
  { id: 1, slug: 'attractions', label: 'Attractions', color: 'var(--cat-1)', icon: Landmark },
  { id: 2, slug: 'activities', label: 'Activities', color: 'var(--cat-2)', icon: Ticket },
  { id: 3, slug: 'food', label: 'Food & drink', color: 'var(--cat-3)', icon: UtensilsCrossed },
  { id: 4, slug: 'shopping', label: 'Shopping', color: 'var(--cat-4)', icon: ShoppingBag },
  { id: 5, slug: 'nature', label: 'Nature', color: 'var(--cat-5)', icon: Trees },
  { id: 6, slug: 'events', label: 'Events', color: 'var(--cat-6)', icon: PartyPopper }
]

const UNCATEGORISED: CategoryInfo = {
  id: 0,
  slug: 'other',
  label: 'Other',
  color: 'var(--cat-0)',
  icon: CircleDot
}

/** Raw hex colours for places where CSS variables can't be used (map pin HTML is fine, but kept explicit). */
export const CATEGORY_HEX: Record<number, string> = {
  0: '#64748b',
  1: '#7c3aed',
  2: '#0284c7',
  3: '#ea580c',
  4: '#db2777',
  5: '#16a34a',
  6: '#ca8a04'
}

export function category(id: number | null | undefined): CategoryInfo {
  return CATEGORIES.find((c) => c.id === id) ?? UNCATEGORISED
}
