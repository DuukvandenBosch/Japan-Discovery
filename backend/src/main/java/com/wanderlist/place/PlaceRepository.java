package com.wanderlist.place;

import com.wanderlist.place.provider.PlaceCandidate;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PlaceRepository {

    /** A stored place. */
    public record PlaceRow(
            UUID id, String provider, String externalId, String name, String address, double lat, double lng,
            Integer categoryId, String primaryType, BigDecimal rating, Integer ratingCount, Integer priceLevel,
            String website, String mapsUrl, String summary, String photoRef, OffsetDateTime fetchedAt) {
    }

    /** What the community has done with a place. */
    public record PlaceStats(long saves, long reviews, Double averageRating) {}

    static final String COLUMNS = "p.id, p.provider, p.external_id, p.name, p.address, p.lat, p.lng, p.category_id, "
            + "p.primary_type, p.rating, p.rating_count, p.price_level, p.website, p.maps_url, p.summary, "
            + "p.photo_ref, p.fetched_at";

    private final JdbcClient jdbc;

    public PlaceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Insert or refresh a provider place; returns its id. Missing optional fields keep their stored value. */
    public UUID upsert(PlaceCandidate c) {
        return jdbc.sql("""
                INSERT INTO place (provider, external_id, name, address, lat, lng, category_id, primary_type, rating,
                                   rating_count, price_level, website, maps_url, summary, photo_ref, fetched_at)
                VALUES (:provider, :externalId, :name, :address, :lat, :lng, :categoryId, :primaryType, :rating,
                        :ratingCount, :priceLevel, :website, :mapsUrl, :summary, :photoRef, now())
                ON CONFLICT (provider, external_id) DO UPDATE SET
                    name = EXCLUDED.name,
                    address = COALESCE(EXCLUDED.address, place.address),
                    lat = EXCLUDED.lat,
                    lng = EXCLUDED.lng,
                    category_id = COALESCE(EXCLUDED.category_id, place.category_id),
                    primary_type = COALESCE(EXCLUDED.primary_type, place.primary_type),
                    rating = COALESCE(EXCLUDED.rating, place.rating),
                    rating_count = COALESCE(EXCLUDED.rating_count, place.rating_count),
                    price_level = COALESCE(EXCLUDED.price_level, place.price_level),
                    website = COALESCE(EXCLUDED.website, place.website),
                    maps_url = COALESCE(EXCLUDED.maps_url, place.maps_url),
                    summary = COALESCE(EXCLUDED.summary, place.summary),
                    photo_ref = COALESCE(EXCLUDED.photo_ref, place.photo_ref),
                    fetched_at = now()
                RETURNING id
                """)
                .param("provider", c.provider())
                .param("externalId", c.externalId())
                .param("name", truncate(c.name(), 300))
                .param("address", truncate(c.address(), 500))
                .param("lat", c.lat())
                .param("lng", c.lng())
                .param("categoryId", c.categoryId())
                .param("primaryType", truncate(c.primaryType(), 100))
                .param("rating", c.rating() == null ? null : BigDecimal.valueOf(c.rating()).setScale(1, java.math.RoundingMode.HALF_UP))
                .param("ratingCount", c.ratingCount())
                .param("priceLevel", c.priceLevel())
                .param("website", truncate(c.website(), 1000))
                .param("mapsUrl", truncate(c.mapsUrl(), 1000))
                .param("summary", c.summary())
                .param("photoRef", truncate(c.photoRef(), 1000))
                .query(UUID.class)
                .single();
    }

    public Optional<PlaceRow> find(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM place p WHERE p.id = :id")
                .param("id", id)
                .query(PlaceRow.class)
                .optional();
    }

    public List<PlaceRow> findAll(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT " + COLUMNS + " FROM place p WHERE p.id IN (:ids)")
                .param("ids", ids)
                .query(PlaceRow.class)
                .list();
    }

    public PlaceStats stats(UUID placeId) {
        return jdbc.sql("""
                SELECT (SELECT count(*) FROM bucket_list_item b WHERE b.place_id = :id) AS saves,
                       (SELECT count(*) FROM review r WHERE r.place_id = :id) AS reviews,
                       (SELECT avg(r.rating)::float8 FROM review r WHERE r.place_id = :id) AS average_rating
                """)
                .param("id", placeId)
                .query(PlaceStats.class)
                .single();
    }

    /** Places the community saves and reviews most, optionally limited to a category. */
    public List<PlaceRow> popular(Integer categoryId, int limit) {
        return jdbc.sql("SELECT " + COLUMNS + " " + """
                 FROM place p
                 JOIN (
                     SELECT place_id, sum(score) AS score, max(at) AS last_at FROM (
                         SELECT place_id, 1 AS score, created_at AS at FROM bucket_list_item WHERE place_id IS NOT NULL
                         UNION ALL
                         SELECT place_id, 2 AS score, created_at AS at FROM review
                     ) activity GROUP BY place_id
                 ) a ON a.place_id = p.id
                 WHERE (CAST(:categoryId AS smallint) IS NULL OR p.category_id = :categoryId)
                 ORDER BY a.score DESC, a.last_at DESC
                 LIMIT :limit
                """)
                .param("categoryId", categoryId)
                .param("limit", limit)
                .query(PlaceRow.class)
                .list();
    }

    /** For the signed-in user: which of these places are already on their bucket list (place id → item id). */
    public Map<UUID, UUID> savedItemIds(UUID userId, Collection<UUID> placeIds) {
        if (userId == null || placeIds.isEmpty()) {
            return Map.of();
        }
        record Saved(UUID placeId, UUID id) {}
        return jdbc.sql("SELECT place_id, id FROM bucket_list_item WHERE user_id = :user AND place_id IN (:ids)")
                .param("user", userId)
                .param("ids", placeIds)
                .query(Saved.class)
                .list()
                .stream()
                .collect(Collectors.toMap(Saved::placeId, Saved::id));
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
