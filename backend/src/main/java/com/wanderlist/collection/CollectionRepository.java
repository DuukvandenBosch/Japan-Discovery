package com.wanderlist.collection;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CollectionRepository {

    /** A collection with its owner and the first item's place photo (fallback cover). */
    public record CollectionRow(
            UUID id, UUID ownerId, String ownerHandle, String ownerDisplayName, String name, String description,
            String coverUrl, String visibility, int itemCount, UUID firstPlaceId, boolean firstPlaceHasPhoto,
            OffsetDateTime updatedAt) {
    }

    private static final String SELECT = """
            SELECT c.id, c.owner_id, u.handle AS owner_handle, u.display_name AS owner_display_name, c.name,
                   c.description, c.cover_url, c.visibility,
                   (SELECT count(*)::int FROM collection_item ci WHERE ci.collection_id = c.id) AS item_count,
                   first.place_id AS first_place_id,
                   COALESCE(first.photo_ref IS NOT NULL, false) AS first_place_has_photo,
                   c.updated_at
            FROM collection c
            JOIN app_user u ON u.id = c.owner_id
            LEFT JOIN LATERAL (
                SELECT p.id AS place_id, p.photo_ref FROM collection_item ci
                JOIN bucket_list_item b ON b.id = ci.item_id
                JOIN place p ON p.id = b.place_id
                WHERE ci.collection_id = c.id
                ORDER BY (p.photo_ref IS NULL), ci.position
                LIMIT 1
            ) first ON true
            """;

    private final JdbcClient jdbc;

    public CollectionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<CollectionRow> find(UUID id) {
        return jdbc.sql(SELECT + " WHERE c.id = :id").param("id", id).query(CollectionRow.class).optional();
    }

    public List<CollectionRow> listByOwner(UUID ownerId) {
        return jdbc.sql(SELECT + " WHERE c.owner_id = :owner ORDER BY c.updated_at DESC")
                .param("owner", ownerId).query(CollectionRow.class).list();
    }

    public List<CollectionRow> listPublicByOwner(UUID ownerId) {
        return jdbc.sql(SELECT + " WHERE c.owner_id = :owner AND c.visibility = 'PUBLIC' ORDER BY c.updated_at DESC")
                .param("owner", ownerId).query(CollectionRow.class).list();
    }

    /** Public collections with at least one entry, for Community. Private profiles are excluded. */
    public List<CollectionRow> listPublic(String query, int limit) {
        String like = query == null || query.isBlank() ? null : "%" + query.trim().replace("%", "\\%") + "%";
        return jdbc.sql(SELECT + " " + """
                 WHERE c.visibility = 'PUBLIC' AND u.profile_public
                   AND EXISTS (SELECT 1 FROM collection_item ci WHERE ci.collection_id = c.id)
                   AND (CAST(:like AS varchar) IS NULL OR c.name ILIKE :like OR c.description ILIKE :like)
                 ORDER BY c.updated_at DESC LIMIT :limit
                """)
                .param("like", like).param("limit", limit)
                .query(CollectionRow.class).list();
    }

    /** Item ids in display order. */
    public List<UUID> itemIds(UUID collectionId) {
        return jdbc.sql("SELECT item_id FROM collection_item WHERE collection_id = :id ORDER BY position, added_at")
                .param("id", collectionId).query(UUID.class).list();
    }

    public UUID insert(UUID ownerId, String name, String description, String coverUrl, String visibility) {
        return jdbc.sql("""
                INSERT INTO collection (owner_id, name, description, cover_url, visibility)
                VALUES (:owner, :name, :description, :cover, :visibility) RETURNING id
                """)
                .param("owner", ownerId).param("name", name).param("description", description)
                .param("cover", coverUrl).param("visibility", visibility)
                .query(UUID.class).single();
    }

    public void update(UUID id, String name, String description, String coverUrl, String visibility) {
        jdbc.sql("""
                UPDATE collection SET name = :name, description = :description, cover_url = :cover,
                       visibility = :visibility, updated_at = now() WHERE id = :id
                """)
                .param("id", id).param("name", name).param("description", description)
                .param("cover", coverUrl).param("visibility", visibility).update();
    }

    public void delete(UUID id) {
        jdbc.sql("DELETE FROM collection WHERE id = :id").param("id", id).update();
    }

    public void addItem(UUID collectionId, UUID itemId) {
        jdbc.sql("""
                INSERT INTO collection_item (collection_id, item_id, position)
                VALUES (:c, :i, (SELECT COALESCE(max(position), -1) + 1 FROM collection_item WHERE collection_id = :c))
                ON CONFLICT DO NOTHING
                """)
                .param("c", collectionId).param("i", itemId).update();
        touch(collectionId);
    }

    public void removeItem(UUID collectionId, UUID itemId) {
        jdbc.sql("DELETE FROM collection_item WHERE collection_id = :c AND item_id = :i")
                .param("c", collectionId).param("i", itemId).update();
        touch(collectionId);
    }

    public void setPosition(UUID collectionId, UUID itemId, int position) {
        jdbc.sql("UPDATE collection_item SET position = :p WHERE collection_id = :c AND item_id = :i")
                .param("p", position).param("c", collectionId).param("i", itemId).update();
    }

    public void touch(UUID collectionId) {
        jdbc.sql("UPDATE collection SET updated_at = now() WHERE id = :id").param("id", collectionId).update();
    }
}
