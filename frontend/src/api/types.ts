/** Types mirroring the backend's API responses (see the *Dtos.java classes). */

export type Uuid = string
export type ItemStatus = 'WANT' | 'PLANNED' | 'VISITED'
export type Visibility = 'PRIVATE' | 'LINK' | 'PUBLIC'
export type ExpenseCategory = 'ACCOMMODATION' | 'TRANSPORT' | 'FOOD' | 'ACTIVITIES' | 'SHOPPING' | 'OTHER'

export interface PlaceSummary {
  id: Uuid
  name: string
  address: string | null
  lat: number
  lng: number
  categoryId: number | null
  rating: number | null
  ratingCount: number | null
  priceLevel: number | null
  photoUrl: string | null
  provider: string
  /** The signed-in user's own bucket-list item for this place, if saved. */
  savedItemId: Uuid | null
}

export interface PlaceDetail {
  place: PlaceSummary
  website: string | null
  mapsUrl: string | null
  summary: string | null
  attribution: string
  saves: number
  reviews: number
  communityRating: number | null
}

export interface BucketItem {
  id: Uuid
  title: string
  notes: string
  categoryId: number | null
  priority: number
  status: ItemStatus
  createdAt: string
  updatedAt: string
  place: PlaceSummary | null
  tags: string[]
  collectionIds: Uuid[]
  visitCount: number
  lastVisitedOn: string | null
}

export interface BucketStats {
  total: number
  want: number
  planned: number
  visited: number
}

export interface TagCount {
  name: string
  count: number
}

export interface Owner {
  handle: string
  displayName: string
}

export interface CollectionSummary {
  id: Uuid
  name: string
  description: string
  coverUrl: string | null
  visibility: Visibility
  itemCount: number
  owner: Owner
  updatedAt: string
}

export interface CollectionEntry {
  itemId: Uuid
  title: string
  categoryId: number | null
  place: PlaceSummary | null
  notes: string | null
  status: ItemStatus | null
}

export interface CollectionDetail {
  collection: CollectionSummary
  mine: boolean
  entries: CollectionEntry[]
}

export interface TripSummary {
  id: Uuid
  name: string
  destination: string
  startDate: string
  endDate: string
  dayCount: number
  budget: number | null
  currency: string
  role: 'OWNER' | 'EDITOR'
  memberCount: number
  itemCount: number
  coverUrl: string | null
  updatedAt: string
}

export interface TripMember {
  handle: string
  displayName: string
  role: 'OWNER' | 'EDITOR'
}

export interface ItineraryEntry {
  id: Uuid
  title: string
  notes: string
  dayNumber: number | null
  position: number
  startTime: string | null
  place: PlaceSummary | null
  bucketListItemId: Uuid | null
  addedBy: string | null
}

export interface Expense {
  id: Uuid
  description: string
  category: ExpenseCategory
  estimatedAmount: number | null
  actualAmount: number | null
  spentOn: string | null
  addedBy: string | null
}

export interface BudgetSummary {
  budget: number | null
  estimatedTotal: number
  actualTotal: number
  remaining: number | null
  byCategory: { category: ExpenseCategory; estimated: number; actual: number }[]
}

export interface TripDetail {
  trip: TripSummary
  notes: string
  members: TripMember[]
  itinerary: ItineraryEntry[]
  expenses: Expense[]
  budget: BudgetSummary
}

export interface Photo {
  id: Uuid
  url: string
}

export interface Visit {
  id: Uuid
  itemId: Uuid
  itemTitle: string
  place: PlaceSummary | null
  visitedOn: string
  rating: number | null
  notes: string
  photos: Photo[]
  reviewId: Uuid | null
  createdAt: string
}

export interface Review {
  id: Uuid
  place: PlaceSummary
  rating: number
  body: string
  visitedOn: string | null
  author: Owner
  photos: Photo[]
  mine: boolean
  createdAt: string
}

export interface Suggestion {
  id: Uuid
  name: string
  description: string
  categoryId: number | null
  address: string
  lat: number | null
  lng: number | null
  status: string
  suggestedByHandle: string
  suggestedByName: string
  createdAt: string
}

export interface PublicProfile {
  handle: string
  displayName: string
  bio: string
  joinedAt: string
  mine: boolean
  profilePublic: boolean
  stats: { saved: number; visited: number; reviews: number; publicCollections: number }
  collections: CollectionSummary[]
  reviews: Review[]
}
