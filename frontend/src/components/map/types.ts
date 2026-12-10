export interface MapMarker {
  id: string
  lat: number
  lng: number
  title: string
  categoryId: number | null
  /** Optional short text shown inside the pin, e.g. an itinerary number. */
  label?: string
  /** Visited / done markers are drawn hollow. */
  muted?: boolean
}

export interface MapView {
  lat: number
  lng: number
  /** Radius of the visible area in metres (capped). */
  radius: number
}
