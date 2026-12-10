import { describe, expect, it } from 'vitest'
import { addDays, distanceMeters, formatDistance, formatMoney, formatTime, parseDate, toIsoDate } from './format'

describe('dates', () => {
  it('parses plain ISO dates as local calendar dates', () => {
    const date = parseDate('2027-03-31')
    expect([date.getFullYear(), date.getMonth(), date.getDate()]).toEqual([2027, 2, 31])
    expect(toIsoDate(date)).toBe('2027-03-31')
  })

  it('adds days across month and year boundaries', () => {
    expect(addDays('2027-03-31', 1)).toBe('2027-04-01')
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01')
    expect(addDays('2027-03-01', -1)).toBe('2027-02-28')
  })
})

describe('numbers', () => {
  it('formats money, falling back when the currency code is unknown', () => {
    expect(formatMoney(null, 'EUR')).toBe('—')
    expect(formatMoney(12.5, 'EUR')).toMatch(/12[.,]50/)
    expect(formatMoney(3, 'NOTACODE')).toBe('3.00 NOTACODE')
  })

  it('formats times and distances', () => {
    expect(formatTime('09:30:00')).toBe('09:30')
    expect(formatTime(null)).toBe('')
    expect(formatDistance(420)).toBe('420 m')
    expect(formatDistance(2345)).toBe('2.3 km')
  })

  it('measures great-circle distance', () => {
    const tokyo = { lat: 35.6812, lng: 139.7671 }
    const kyoto = { lat: 34.9858, lng: 135.7588 }
    expect(distanceMeters(tokyo, kyoto) / 1000).toBeCloseTo(371, -1)
    expect(distanceMeters(tokyo, tokyo)).toBe(0)
  })
})
