import type { SessionInfo } from './auth'
import { http, toApiError } from './http'
import type {
  BucketItem,
  BucketStats,
  CollectionDetail,
  CollectionSummary,
  ExpenseCategory,
  ItemStatus,
  PlaceDetail,
  PlaceSummary,
  Photo,
  PublicProfile,
  Review,
  Suggestion,
  TagCount,
  TripDetail,
  TripSummary,
  Uuid,
  Visibility,
  Visit
} from './types'

async function call<T>(request: Promise<{ data: T }>): Promise<T> {
  try {
    return (await request).data
  } catch (error) {
    throw toApiError(error)
  }
}

/** Drops undefined/empty values so they are not sent as query parameters. */
function params(values: Record<string, string | number | undefined | null>) {
  return Object.fromEntries(Object.entries(values).filter(([, v]) => v !== undefined && v !== null && v !== ''))
}

// ---- places ---------------------------------------------------------------

export const placesApi = {
  search: (q: string, opts: { lat?: number; lng?: number; category?: number } = {}) =>
    call(http.get<PlaceSummary[]>('/places/search', { params: params({ q, ...opts }) })),
  nearby: (lat: number, lng: number, radius: number, category?: number) =>
    call(http.get<PlaceSummary[]>('/places/nearby', { params: params({ lat, lng, radius, category }) })),
  popular: (category?: number) => call(http.get<PlaceSummary[]>('/places/popular', { params: params({ category }) })),
  get: (id: Uuid) => call(http.get<PlaceDetail>(`/places/${id}`)),
  reviews: (id: Uuid) => call(http.get<Review[]>(`/places/${id}/reviews`)),
  provider: () => call(http.get<{ provider: string }>('/places/provider'))
}

// ---- bucket list ----------------------------------------------------------

export interface BucketFilter {
  status?: ItemStatus
  category?: number
  tag?: string
  q?: string
  sort?: 'recent' | 'priority' | 'title'
}

export interface BucketItemInput {
  placeId?: Uuid
  title?: string
  notes?: string
  categoryId?: number | null
  priority?: number
  status?: ItemStatus
  tags?: string[]
}

export const bucketApi = {
  list: (filter: BucketFilter = {}) => call(http.get<BucketItem[]>('/bucket-list', { params: params({ ...filter }) })),
  stats: () => call(http.get<BucketStats>('/bucket-list/stats')),
  tags: () => call(http.get<TagCount[]>('/bucket-list/tags')),
  get: (id: Uuid) => call(http.get<BucketItem>(`/bucket-list/${id}`)),
  create: (input: BucketItemInput) => call(http.post<BucketItem>('/bucket-list', input)),
  update: (id: Uuid, input: BucketItemInput) => call(http.patch<BucketItem>(`/bucket-list/${id}`, input)),
  remove: (id: Uuid) => call(http.delete<void>(`/bucket-list/${id}`))
}

// ---- collections ----------------------------------------------------------

export interface CollectionInput {
  name?: string
  description?: string
  coverUrl?: string
  visibility?: Visibility
}

export const collectionsApi = {
  mine: () => call(http.get<CollectionSummary[]>('/collections')),
  get: (id: Uuid) => call(http.get<CollectionDetail>(`/collections/${id}`)),
  create: (input: CollectionInput) => call(http.post<CollectionSummary>('/collections', input)),
  update: (id: Uuid, input: CollectionInput) => call(http.patch<CollectionSummary>(`/collections/${id}`, input)),
  remove: (id: Uuid) => call(http.delete<void>(`/collections/${id}`)),
  addItem: (id: Uuid, itemId: Uuid) => call(http.post<void>(`/collections/${id}/items`, { itemId })),
  removeItem: (id: Uuid, itemId: Uuid) => call(http.delete<void>(`/collections/${id}/items/${itemId}`)),
  reorder: (id: Uuid, itemIds: Uuid[]) => call(http.put<void>(`/collections/${id}/items/order`, { itemIds })),
  publicList: (q?: string) => call(http.get<CollectionSummary[]>('/community/collections', { params: params({ q }) }))
}

// ---- trips ----------------------------------------------------------------

export interface TripInput {
  name?: string
  destination?: string
  startDate?: string
  endDate?: string
  budget?: number | null
  clearBudget?: boolean
  currency?: string
  notes?: string
}

export interface PlanInput {
  bucketListItemId?: Uuid
  placeId?: Uuid
  title?: string
  notes?: string
  /** 0 = unscheduled (updates only). */
  dayNumber?: number | null
  startTime?: string
}

export interface ExpenseInput {
  description: string
  category: ExpenseCategory
  estimatedAmount: number | null
  actualAmount: number | null
  spentOn: string | null
}

export const tripsApi = {
  list: () => call(http.get<TripSummary[]>('/trips')),
  get: (id: Uuid) => call(http.get<TripDetail>(`/trips/${id}`)),
  create: (input: TripInput) => call(http.post<TripSummary>('/trips', input)),
  update: (id: Uuid, input: TripInput) => call(http.patch<TripDetail>(`/trips/${id}`, input)),
  remove: (id: Uuid) => call(http.delete<void>(`/trips/${id}`)),
  addMember: (id: Uuid, handle: string) => call(http.post<TripDetail>(`/trips/${id}/members`, { handle })),
  removeMember: (id: Uuid, handle: string) => call(http.delete<void>(`/trips/${id}/members/${handle}`)),
  addPlan: (id: Uuid, input: PlanInput) => call(http.post<TripDetail>(`/trips/${id}/items`, input)),
  updatePlan: (id: Uuid, itemId: Uuid, input: PlanInput) =>
    call(http.patch<TripDetail>(`/trips/${id}/items/${itemId}`, input)),
  removePlan: (id: Uuid, itemId: Uuid) => call(http.delete<TripDetail>(`/trips/${id}/items/${itemId}`)),
  arrange: (id: Uuid, placements: { id: Uuid; dayNumber: number; position: number }[]) =>
    call(http.put<TripDetail>(`/trips/${id}/items/arrangement`, { placements })),
  addExpense: (id: Uuid, input: ExpenseInput) => call(http.post<TripDetail>(`/trips/${id}/expenses`, input)),
  updateExpense: (id: Uuid, expenseId: Uuid, input: ExpenseInput) =>
    call(http.put<TripDetail>(`/trips/${id}/expenses/${expenseId}`, input)),
  removeExpense: (id: Uuid, expenseId: Uuid) => call(http.delete<TripDetail>(`/trips/${id}/expenses/${expenseId}`))
}

// ---- journal --------------------------------------------------------------

export interface VisitInput {
  visitedOn: string
  rating: number | null
  notes: string
}

export interface ReviewInput {
  placeId: Uuid
  visitId?: Uuid
  rating: number
  body: string
  visitedOn?: string | null
  includePhotos?: boolean
}

export const journalApi = {
  history: () => call(http.get<Visit[]>('/visits')),
  visits: (itemId: Uuid) => call(http.get<Visit[]>(`/bucket-list/${itemId}/visits`)),
  addVisit: (itemId: Uuid, input: VisitInput) => call(http.post<Visit>(`/bucket-list/${itemId}/visits`, input)),
  updateVisit: (id: Uuid, input: VisitInput) => call(http.put<Visit>(`/visits/${id}`, input)),
  removeVisit: (id: Uuid) => call(http.delete<void>(`/visits/${id}`)),
  uploadPhoto: (visitId: Uuid, file: File) => {
    const form = new FormData()
    form.append('file', file)
    return call(http.post<Photo>(`/visits/${visitId}/photos`, form, { timeout: 60_000 }))
  },
  removePhoto: (id: Uuid) => call(http.delete<void>(`/photos/${id}`)),
  publishReview: (input: ReviewInput) => call(http.post<Review>('/reviews', input)),
  updateReview: (id: Uuid, input: { rating?: number; body?: string }) =>
    call(http.patch<Review>(`/reviews/${id}`, input)),
  removeReview: (id: Uuid) => call(http.delete<void>(`/reviews/${id}`))
}

// ---- community ------------------------------------------------------------

export interface SuggestionInput {
  name: string
  description: string
  categoryId: number
  address: string
  lat: number | null
  lng: number | null
}

export const communityApi = {
  reviews: () => call(http.get<Review[]>('/community/reviews')),
  suggestions: () => call(http.get<Suggestion[]>('/community/suggestions')),
  suggest: (input: SuggestionInput) => call(http.post<Suggestion>('/suggestions', input)),
  profile: (handle: string) => call(http.get<PublicProfile>(`/users/${encodeURIComponent(handle)}`)),
  updateProfile: (input: { displayName?: string; bio?: string; profilePublic?: boolean }) =>
    call(http.patch<SessionInfo>('/me/profile', input))
}
