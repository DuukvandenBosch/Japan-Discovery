package com.wanderlist.place.provider;

/**
 * A place as a provider describes it, before it is stored.
 *
 * @param photoRef provider-specific photo reference (a Google photo name or an image URL), or null
 * @param priceLevel 0 (free) to 4 (very expensive), or null
 */
public record PlaceCandidate(
        String provider,
        String externalId,
        String name,
        String address,
        double lat,
        double lng,
        Integer categoryId,
        String primaryType,
        Double rating,
        Integer ratingCount,
        Integer priceLevel,
        String website,
        String mapsUrl,
        String summary,
        String photoRef) {
}
