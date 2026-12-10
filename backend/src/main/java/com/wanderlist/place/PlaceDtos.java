package com.wanderlist.place;

import com.wanderlist.place.PlaceRepository.PlaceRow;
import com.wanderlist.place.PlaceRepository.PlaceStats;
import java.util.UUID;

/** API shapes for places. Everything here is public data. */
public final class PlaceDtos {

    private PlaceDtos() {}

    /** A place on a card or a map. {@code savedItemId} is the caller's own bucket-list item, if any. */
    public record PlaceSummary(
            UUID id, String name, String address, double lat, double lng, Integer categoryId, Double rating,
            Integer ratingCount, Integer priceLevel, String photoUrl, String provider, UUID savedItemId) {

        public static PlaceSummary from(PlaceRow row, UUID savedItemId) {
            return new PlaceSummary(row.id(), row.name(), row.address(), row.lat(), row.lng(), row.categoryId(),
                    row.rating() == null ? null : row.rating().doubleValue(), row.ratingCount(), row.priceLevel(),
                    PlaceDtos.photoUrl(row), row.provider(), savedItemId);
        }
    }

    public record PlaceDetail(
            PlaceSummary place, String website, String mapsUrl, String summary, String attribution,
            long saves, long reviews, Double communityRating) {

        public static PlaceDetail from(PlaceRow row, PlaceStats stats, UUID savedItemId, String attribution) {
            return new PlaceDetail(PlaceSummary.from(row, savedItemId), row.website(), row.mapsUrl(), row.summary(),
                    attribution, stats.saves(), stats.reviews(), stats.averageRating());
        }
    }

    public record Category(int id, String slug, String name) {}

    /** Photos are always served through the backend, which never exposes provider keys. */
    public static String photoUrl(PlaceRow row) {
        return row.photoRef() == null ? null : "/api/v1/places/" + row.id() + "/photo";
    }
}
