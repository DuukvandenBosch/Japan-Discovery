import type { QueryClient } from '@tanstack/vue-query'

/**
 * Query-key prefixes. Saving, visiting or removing an item changes what several
 * screens show (place cards' saved state, stats, collections), so writes invalidate
 * these groups together.
 */
export function refreshPersonalData(client: QueryClient): Promise<unknown> {
  return Promise.all(
    ['bucket', 'places', 'place', 'collections', 'collection', 'journal', 'profile', 'trips'].map((key) =>
      client.invalidateQueries({ queryKey: [key] })
    )
  )
}
