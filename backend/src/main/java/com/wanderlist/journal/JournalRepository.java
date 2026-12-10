package com.wanderlist.journal;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JournalRepository {

    public record VisitRow(
            UUID id, UUID itemId, UUID userId, String itemTitle, UUID placeId, LocalDate visitedOn, Integer rating,
            String notes, UUID reviewId, OffsetDateTime createdAt) {
    }

    public record ReviewRow(
            UUID id, UUID placeId, UUID userId, UUID visitId, int rating, String body, LocalDate visitedOn,
            String authorHandle, String authorDisplayName, OffsetDateTime createdAt) {
    }

    public record PhotoRow(UUID id, UUID ownerId, UUID visitId, UUID reviewId, String storageKey, String contentType) {}

    private static final String VISIT_SELECT = """
            SELECT v.id, v.item_id, v.user_id, b.title AS item_title, b.place_id, v.visited_on, v.rating, v.notes,
                   (SELECT r.id FROM review r WHERE r.visit_id = v.id) AS review_id, v.created_at
            FROM visit v JOIN bucket_list_item b ON b.id = v.item_id
            """;

    private static final String REVIEW_SELECT = """
            SELECT r.id, r.place_id, r.user_id, r.visit_id, r.rating, r.body, r.visited_on,
                   u.handle AS author_handle, u.display_name AS author_display_name, r.created_at
            FROM review r JOIN app_user u ON u.id = r.user_id
            """;

    private final JdbcClient jdbc;

    public JournalRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // ---- visits -------------------------------------------------------------

    public Optional<VisitRow> visit(UUID id, UUID userId) {
        return jdbc.sql(VISIT_SELECT + " WHERE v.id = :id AND v.user_id = :user")
                .param("id", id).param("user", userId).query(VisitRow.class).optional();
    }

    public List<VisitRow> visitsForItem(UUID itemId, UUID userId) {
        return jdbc.sql(VISIT_SELECT + " WHERE v.item_id = :item AND v.user_id = :user ORDER BY v.visited_on DESC")
                .param("item", itemId).param("user", userId).query(VisitRow.class).list();
    }

    public List<VisitRow> visitsOf(UUID userId) {
        return jdbc.sql(VISIT_SELECT + " WHERE v.user_id = :user ORDER BY v.visited_on DESC, v.created_at DESC LIMIT 500")
                .param("user", userId).query(VisitRow.class).list();
    }

    public UUID insertVisit(UUID itemId, UUID userId, LocalDate visitedOn, Integer rating, String notes) {
        return jdbc.sql("""
                INSERT INTO visit (item_id, user_id, visited_on, rating, notes)
                VALUES (:item, :user, :on, :rating, :notes) RETURNING id
                """)
                .param("item", itemId).param("user", userId).param("on", visitedOn).param("rating", rating)
                .param("notes", notes).query(UUID.class).single();
    }

    public void updateVisit(UUID id, LocalDate visitedOn, Integer rating, String notes) {
        jdbc.sql("UPDATE visit SET visited_on = :on, rating = :rating, notes = :notes WHERE id = :id")
                .param("id", id).param("on", visitedOn).param("rating", rating).param("notes", notes).update();
    }

    public void deleteVisit(UUID id) {
        jdbc.sql("DELETE FROM visit WHERE id = :id").param("id", id).update();
    }

    public int countVisits(UUID itemId) {
        return jdbc.sql("SELECT count(*)::int FROM visit WHERE item_id = :item").param("item", itemId)
                .query(Integer.class).single();
    }

    // ---- reviews ------------------------------------------------------------

    public Optional<ReviewRow> review(UUID id) {
        return jdbc.sql(REVIEW_SELECT + " WHERE r.id = :id").param("id", id).query(ReviewRow.class).optional();
    }

    public boolean hasReview(UUID placeId, UUID userId) {
        return jdbc.sql("SELECT count(*) > 0 FROM review WHERE place_id = :place AND user_id = :user")
                .param("place", placeId).param("user", userId).query(Boolean.class).single();
    }

    public List<ReviewRow> reviewsForPlace(UUID placeId) {
        return jdbc.sql(REVIEW_SELECT + " WHERE r.place_id = :place ORDER BY r.created_at DESC LIMIT 100")
                .param("place", placeId).query(ReviewRow.class).list();
    }

    public List<ReviewRow> reviewsBy(UUID userId, int limit) {
        return jdbc.sql(REVIEW_SELECT + " WHERE r.user_id = :user ORDER BY r.created_at DESC LIMIT :limit")
                .param("user", userId).param("limit", limit).query(ReviewRow.class).list();
    }

    public List<ReviewRow> recentReviews(int limit) {
        return jdbc.sql(REVIEW_SELECT + " WHERE u.profile_public ORDER BY r.created_at DESC LIMIT :limit")
                .param("limit", limit).query(ReviewRow.class).list();
    }

    public UUID insertReview(UUID placeId, UUID userId, UUID visitId, int rating, String body, LocalDate visitedOn) {
        return jdbc.sql("""
                INSERT INTO review (place_id, user_id, visit_id, rating, body, visited_on)
                VALUES (:place, :user, :visit, :rating, :body, :on) RETURNING id
                """)
                .param("place", placeId).param("user", userId).param("visit", visitId).param("rating", rating)
                .param("body", body).param("on", visitedOn).query(UUID.class).single();
    }

    public void updateReview(UUID id, int rating, String body) {
        jdbc.sql("UPDATE review SET rating = :rating, body = :body, updated_at = now() WHERE id = :id")
                .param("id", id).param("rating", rating).param("body", body).update();
    }

    public void deleteReview(UUID id) {
        jdbc.sql("DELETE FROM review WHERE id = :id").param("id", id).update();
    }

    // ---- photos -------------------------------------------------------------

    public Optional<PhotoRow> photo(UUID id) {
        return jdbc.sql("SELECT id, owner_id, visit_id, review_id, storage_key, content_type FROM photo WHERE id = :id")
                .param("id", id).query(PhotoRow.class).optional();
    }

    public UUID insertPhoto(UUID ownerId, UUID visitId, String key, String contentType, int size) {
        return jdbc.sql("""
                INSERT INTO photo (owner_id, visit_id, storage_key, content_type, size_bytes)
                VALUES (:owner, :visit, :key, :type, :size) RETURNING id
                """)
                .param("owner", ownerId).param("visit", visitId).param("key", key).param("type", contentType)
                .param("size", size).query(UUID.class).single();
    }

    public void deletePhoto(UUID id) {
        jdbc.sql("DELETE FROM photo WHERE id = :id").param("id", id).update();
    }

    public int countPhotos(UUID visitId) {
        return jdbc.sql("SELECT count(*)::int FROM photo WHERE visit_id = :visit").param("visit", visitId)
                .query(Integer.class).single();
    }

    public List<String> photoKeysForVisit(UUID visitId) {
        return jdbc.sql("SELECT storage_key FROM photo WHERE visit_id = :visit").param("visit", visitId)
                .query(String.class).list();
    }

    public void attachVisitPhotosToReview(UUID visitId, UUID reviewId) {
        jdbc.sql("UPDATE photo SET review_id = :review WHERE visit_id = :visit")
                .param("review", reviewId).param("visit", visitId).update();
    }

    public Map<UUID, List<UUID>> photoIds(String column, Collection<UUID> ownerIds) {
        Map<UUID, List<UUID>> result = new HashMap<>();
        if (ownerIds.isEmpty()) {
            return result;
        }
        if (!column.equals("visit_id") && !column.equals("review_id")) {
            throw new IllegalArgumentException(column);
        }
        record Link(UUID parent, UUID id) {}
        jdbc.sql("SELECT " + column + " AS parent, id FROM photo WHERE " + column + " IN (:ids) ORDER BY created_at")
                .param("ids", ownerIds).query(Link.class).list()
                .forEach(l -> result.computeIfAbsent(l.parent(), k -> new ArrayList<>()).add(l.id()));
        return result;
    }
}
