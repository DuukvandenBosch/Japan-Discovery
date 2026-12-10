import type { Component } from 'vue'
import { Bookmark, CircleUser, Compass, FolderHeart, Luggage, Map as MapIcon, Users } from 'lucide-vue-next'

export interface NavItem {
  /** Route name. */
  name: string
  label: string
  icon: Component
  /** Shown in the mobile bottom bar (max 5); the rest live in the mobile top bar. */
  primaryOnMobile: boolean
}

/** The main sections, in display order. Single source for every navigation component. */
export const NAV_ITEMS: readonly NavItem[] = [
  { name: 'discover', label: 'Discover', icon: Compass, primaryOnMobile: true },
  { name: 'bucket-list', label: 'Bucket list', icon: Bookmark, primaryOnMobile: true },
  { name: 'collections', label: 'Collections', icon: FolderHeart, primaryOnMobile: true },
  { name: 'trips', label: 'Trips', icon: Luggage, primaryOnMobile: true },
  { name: 'map', label: 'Map', icon: MapIcon, primaryOnMobile: true },
  { name: 'community', label: 'Community', icon: Users, primaryOnMobile: false },
  { name: 'profile', label: 'Profile', icon: CircleUser, primaryOnMobile: false }
]
