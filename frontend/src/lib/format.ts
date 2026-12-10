import type { ExpenseCategory, ItemStatus, Visibility } from '@/api/types'

/** The visitor's own locale and conventions, so the app works internationally. */
const locale = typeof navigator !== 'undefined' ? navigator.language : 'en'

/** Parses a plain ISO date (yyyy-mm-dd) as a local calendar date, not UTC midnight. */
export function parseDate(value: string): Date {
  const [y, m, d] = value.slice(0, 10).split('-').map(Number)
  return new Date(y ?? 1970, (m ?? 1) - 1, d ?? 1)
}

export function toIsoDate(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function today(): string {
  return toIsoDate(new Date())
}

export function addDays(iso: string, days: number): string {
  const date = parseDate(iso)
  date.setDate(date.getDate() + days)
  return toIsoDate(date)
}

export function formatDate(value: string | null | undefined, style: 'short' | 'long' = 'short'): string {
  if (!value) return ''
  const date = value.length <= 10 ? parseDate(value) : new Date(value)
  return new Intl.DateTimeFormat(locale, {
    day: 'numeric',
    month: style === 'long' ? 'long' : 'short',
    year: 'numeric'
  }).format(date)
}

export function formatDayHeading(startDate: string, dayNumber: number): string {
  const date = parseDate(addDays(startDate, dayNumber - 1))
  return new Intl.DateTimeFormat(locale, { weekday: 'short', day: 'numeric', month: 'short' }).format(date)
}

export function formatDateRange(start: string, end: string): string {
  const a = parseDate(start)
  const b = parseDate(end)
  const format = new Intl.DateTimeFormat(locale, { day: 'numeric', month: 'short', year: 'numeric' })
  return typeof format.formatRange === 'function'
    ? format.formatRange(a, b)
    : `${format.format(a)} – ${format.format(b)}`
}

export function relativeTime(value: string): string {
  const seconds = (new Date(value).getTime() - Date.now()) / 1000
  const units: [Intl.RelativeTimeFormatUnit, number][] = [
    ['year', 31_536_000],
    ['month', 2_592_000],
    ['week', 604_800],
    ['day', 86_400],
    ['hour', 3_600],
    ['minute', 60]
  ]
  const rtf = new Intl.RelativeTimeFormat(locale, { numeric: 'auto' })
  for (const [unit, size] of units) {
    if (Math.abs(seconds) >= size) return rtf.format(Math.round(seconds / size), unit)
  }
  return rtf.format(0, 'minute')
}

/** Days from today until the given date (negative when it is in the past). */
export function daysUntil(iso: string): number {
  const start = parseDate(today()).getTime()
  return Math.round((parseDate(iso).getTime() - start) / 86_400_000)
}

export function formatMoney(amount: number | null | undefined, currency: string): string {
  if (amount === null || amount === undefined) return '—'
  try {
    return new Intl.NumberFormat(locale, { style: 'currency', currency, maximumFractionDigits: 2 }).format(amount)
  } catch {
    return `${amount.toFixed(2)} ${currency}`
  }
}

export function formatTime(value: string | null): string {
  return value ? value.slice(0, 5) : ''
}

export function formatDistance(meters: number): string {
  return meters < 1000 ? `${Math.round(meters)} m` : `${(meters / 1000).toFixed(1)} km`
}

export const STATUS_LABELS: Record<ItemStatus, string> = {
  WANT: 'Want to go',
  PLANNED: 'Planned',
  VISITED: 'Been there'
}

export const PRIORITY_LABELS: Record<number, string> = {
  1: 'Someday',
  2: 'Would love to',
  3: 'Must do'
}

export const VISIBILITY_LABELS: Record<Visibility, { label: string; hint: string }> = {
  PRIVATE: { label: 'Private', hint: 'Only you can see it.' },
  LINK: { label: 'Anyone with the link', hint: 'Not listed, but anyone you send the link to can view it.' },
  PUBLIC: { label: 'Public', hint: 'Listed in Community and on your profile (if your profile is public).' }
}

export const EXPENSE_LABELS: Record<ExpenseCategory, string> = {
  ACCOMMODATION: 'Stay',
  TRANSPORT: 'Transport',
  FOOD: 'Food',
  ACTIVITIES: 'Activities',
  SHOPPING: 'Shopping',
  OTHER: 'Other'
}

export const COMMON_CURRENCIES = ['EUR', 'USD', 'GBP', 'JPY', 'AUD', 'CAD', 'CHF', 'CNY', 'KRW', 'SGD', 'THB', 'NZD']

/** Great-circle distance in metres. */
export function distanceMeters(a: { lat: number; lng: number }, b: { lat: number; lng: number }): number {
  const rad = Math.PI / 180
  const dLat = (b.lat - a.lat) * rad
  const dLng = (b.lng - a.lng) * rad
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(a.lat * rad) * Math.cos(b.lat * rad) * Math.sin(dLng / 2) ** 2
  return 6_371_000 * 2 * Math.asin(Math.sqrt(h))
}
