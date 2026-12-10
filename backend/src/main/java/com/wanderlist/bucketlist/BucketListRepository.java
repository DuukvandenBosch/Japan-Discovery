package com.wanderlist.bucketlist;

import com.wanderlist.bucketlist.BucketListDtos.TagCount;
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
public class BucketListRepository {

    public record ItemRow(
            UUID id, UUID userId, UUID placeId, String title, String notes, Integer categoryId, int priority,
            String status, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
    }

    public record VisitSummary(UUID itemId, int visitCount, LocalDate lastVisitedOn) {}

    /** Filters for the list view; null means "any". */
    public record Filter(String status, Integer categoryId, String tag, String query, String sort) {}

    private static final String COLUMNS =
            "b.id, b.user_id, b.place_id, b.title, b.notes, b.category_id, b.priority, b.status, b.created_at, b.updated_at";

    private final JdbcClient jdbc;

    public BucketListRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<ItemRow> findOwned(UUID id, UUID userId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM bucket_list_item b WHERE b.id = :id AND b.user_id = :user")
                .param("id", id).param("user", userId)
                .query(ItemRow.class).optional();
    }

    public Optional<UUID> findIdByPlace(UUID userId, UUID placeId) {
        return jdbc.sql("SELECT id FROM bucket_list_item WHERE user_id = :user AND place_id = :place")
                .param("user", userId).param("place", placeId)
                .query(UUID.class).optional();
    }

    public List<ItemRow> list(UUID userId, Filter f) {
        String order = switch (f.sort() == null ? "recent" : f.sort()) {
            case "priority" -> "b.priority ASC, b.created_at DESC";
            case "title" -> "lower(b.title) ASC";
            default -> "b.created_at DESC";
        };
        String like = f.query() == null || f.query().isBlank() ? null : "%" + escapeLike(f.query().trim()) + "%";
        return jdbc.sql("SELECT " + COLUMNS + " " + """
                 FROM bucket_list_item b
                 LEFT JOIN place p ON p.id = b.place_id
                 WHERE b.user_id = :user
                   AND (CAST(:status AS varchar) IS NULL OR b.status = :status)
                   AND (CAST(:category AS smallint) IS NULL OR b.category_id = :category)
                   AND (CAST(:tag AS varchar) IS NULL OR EXISTS (
                        SELECT 1 FROM bucket_list_item_tag bt JOIN tag t ON t.id = bt.tag_id
                        WHERE bt.item_id = b.id AND lower(t.name) = lower(:tag)))
                   AND (CAST(:like AS varchar) IS NULL OR b.title ILIKE :like OR b.notes ILIKE :like
                        OR p.name ILIKE :like OR p.address ILIKE :like)
                 ORDER BY\s""" + order + " LIMIT 1000")
                .param("user", userId)
                .param("status", f.status())
                .param("category", f.categoryId())
                .param("tag", f.tag())
                .param("like", like)
                .query(ItemRow.class).list();
    }

    public UUID insert(UUID userId, UUID placeId, String title, String notes, Integer categoryId, int priority, String status) {
        return jdbc.sql("""
                INSERT INTO bucket_list_item (user_id, place_id, title, notes, category_id, priority, status)
                VALUES (:user, :place, :title, :notes, :category, :priority, :status) RETURNING id
                """)
                .param("user", userId).param("place", placeId).param("title", title).param("notes", notes)
                .param("category", categoryId).param("priority", priority).param("status", status)
                .query(UUID.class).single();
    }

    public void update(UUID id, String title, String notes, Integer categoryId, int priority, String status) {
        jdbc.sql("""
                UPDATE bucket_list_item SET title = :title, notes = :notes, category_id = :category,
                       priority = :priority, status = :status, updated_at = now()
                WHERE id = :id
                """)
                .param("id", id).param("title", title).param("notes", notes).param("category", categoryId)
                .param("priority", priority).param("status", status)
                .update();
    }

    public void setStatus(UUID id, String status) {
        jdbc.sql("UPDATE bucket_list_item SET status = :status, updated_at = now() WHERE id = :id")
                .param("id", id).param("status", status).update();
    }

    public void delete(UUID id) {
        jdbc.sql("DELETE FROM bucket_list_item WHERE id = :id").param("id", id).update();
    }

    // ---- tags ---------------------------------------------------------------

    public void replaceTags(UUID userId, UUID itemId, List<String> names) {
        jdbc.sql("DELETE FROM bucket_list_item_tag WHERE item_id = :item").param("item", itemId).update();
        for (String name : names) {
            UUID tagId = jdbc.sql("""
                    INSERT INTO tag (user_id, name) VALUES (:user, :name)
                    ON CONFLICT (user_id, lower(name)) DO UPDATE SET name = tag.name
                    RETURNING id
                    """)
                    .param("user", userId).param("name", name)
                    .query(UUID.class).single();
            jdbc.sql("INSERT INTO bucket_list_item_tag (item_id, tag_id) VALUES (:item, :tag) ON CONFLICT DO NOTHING")
                    .param("item", itemId).param("tag", tagId).update();
        }
        // Tags nobody uses any more disappear from the tag list.
        jdbc.sql("DELETE FROM tag t WHERE t.user_id = :user AND NOT EXISTS "
                        + "(SELECT 1 FROM bucket_list_item_tag bt WHERE bt.tag_id = t.id)")
                .param("user", userId).update();
    }

    public Map<UUID, List<String>> tagsFor(Collection<UUID> itemIds) {
        Map<UUID, List<String>> result = new HashMap<>();
        if (itemIds.isEmpty()) {
            return result;
        }
        record ItemTag(UUID itemId, String name) {}
        jdbc.sql("SELECT bt.item_id, t.name FROM bucket_list_item_tag bt JOIN tag t ON t.id = bt.tag_id "
                        + "WHERE bt.item_id IN (:ids) ORDER BY lower(t.name)")
                .param("ids", itemIds)
                .query(ItemTag.class).list()
                .forEach(row -> result.computeIfAbsent(row.itemId(), k -> new ArrayList<>()).add(row.name()));
        return result;
    }

    public List<TagCount> tagCounts(UUID userId) {
        return jdbc.sql("""
                SELECT t.name, count(bt.item_id) AS count FROM tag t
                JOIN bucket_list_item_tag bt ON bt.tag_id = t.id
                WHERE t.user_id = :user GROUP BY t.id, t.name ORDER BY count DESC, lower(t.name)
                """)
                .param("user", userId).query(TagCount.class).list();
    }

    // ---- related data -------------------------------------------------------

    public Map<UUID, List<UUID>> collectionIdsFor(Collection<UUID> itemIds) {
        Map<UUID, List<UUID>> result = new HashMap<>();
        if (itemIds.isEmpty()) {
            return result;
        }
        record Link(UUID itemId, UUID collectionId) {}
        jdbc.sql("SELECT item_id, collection_id FROM collection_item WHERE item_id IN (:ids)")
                .param("ids", itemIds)
                .query(Link.class).list()
                .forEach(row -> result.computeIfAbsent(row.itemId(), k -> new ArrayList<>()).add(row.collectionId()));
        return result;
    }

    public Map<UUID, VisitSummary> visitSummaries(Collection<UUID> itemIds) {
        Map<UUID, VisitSummary> result = new HashMap<>();
        if (itemIds.isEmpty()) {
            return result;
        }
        jdbc.sql("SELECT item_id, count(*)::int AS visit_count, max(visited_on) AS last_visited_on "
                        + "FROM visit WHERE item_id IN (:ids) GROUP BY item_id")
                .param("ids", itemIds)
                .query(VisitSummary.class).list()
                .forEach(v -> result.put(v.itemId(), v));
        return result;
    }

    public BucketListDtos.Stats stats(UUID userId) {
        return jdbc.sql("""
                SELECT count(*) AS total,
                       count(*) FILTER (WHERE status = 'WANT') AS want,
                       count(*) FILTER (WHERE status = 'PLANNED') AS planned,
                       count(*) FILTER (WHERE status = 'VISITED') AS visited
                FROM bucket_list_item WHERE user_id = :user
                """)
                .param("user", userId).query(BucketListDtos.Stats.class).single();
    }

    static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
