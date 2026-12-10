package com.wanderlist.trip;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class TripRepository {

    public record TripRow(
            UUID id, UUID ownerId, String name, String destination, LocalDate startDate, LocalDate endDate,
            BigDecimal budget, String currency, String notes, OffsetDateTime updatedAt,
            String role, int memberCount, int itemCount, UUID coverPlaceId) {
    }

    public record MemberRow(UUID userId, String handle, String displayName, String role) {}

    public record ItemRow(
            UUID id, UUID placeId, UUID bucketListItemId, String title, String notes, Integer dayNumber, int position,
            LocalTime startTime, UUID createdBy, String createdByHandle) {
    }

    public record ExpenseRow(
            UUID id, String description, String category, BigDecimal estimatedAmount, BigDecimal actualAmount,
            LocalDate spentOn, String createdByHandle) {
    }

    /** Trips the viewer is a member of; role is the viewer's role. */
    private static final String SELECT = """
            SELECT t.id, t.owner_id, t.name, t.destination, t.start_date, t.end_date, t.budget, t.currency, t.notes,
                   t.updated_at, m.role,
                   (SELECT count(*)::int FROM trip_member x WHERE x.trip_id = t.id) AS member_count,
                   (SELECT count(*)::int FROM itinerary_item i WHERE i.trip_id = t.id) AS item_count,
                   (SELECT i.place_id FROM itinerary_item i JOIN place p ON p.id = i.place_id
                     WHERE i.trip_id = t.id AND p.photo_ref IS NOT NULL
                     ORDER BY i.day_number NULLS LAST, i.position LIMIT 1) AS cover_place_id
            FROM trip t
            JOIN trip_member m ON m.trip_id = t.id AND m.user_id = :viewer
            """;

    private final JdbcClient jdbc;

    public TripRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<TripRow> findForMember(UUID tripId, UUID viewerId) {
        return jdbc.sql(SELECT + " WHERE t.id = :id").param("id", tripId).param("viewer", viewerId)
                .query(TripRow.class).optional();
    }

    public List<TripRow> listForMember(UUID viewerId) {
        return jdbc.sql(SELECT + " ORDER BY t.start_date DESC").param("viewer", viewerId).query(TripRow.class).list();
    }

    public UUID insert(UUID ownerId, String name, String destination, LocalDate start, LocalDate end,
                       BigDecimal budget, String currency, String notes) {
        UUID id = jdbc.sql("""
                INSERT INTO trip (owner_id, name, destination, start_date, end_date, budget, currency, notes)
                VALUES (:owner, :name, :destination, :start, :end, :budget, :currency, :notes) RETURNING id
                """)
                .param("owner", ownerId).param("name", name).param("destination", destination)
                .param("start", start).param("end", end).param("budget", budget).param("currency", currency)
                .param("notes", notes)
                .query(UUID.class).single();
        addMember(id, ownerId, "OWNER");
        return id;
    }

    public void update(UUID id, String name, String destination, LocalDate start, LocalDate end, BigDecimal budget,
                       String currency, String notes) {
        jdbc.sql("""
                UPDATE trip SET name = :name, destination = :destination, start_date = :start, end_date = :end,
                       budget = :budget, currency = :currency, notes = :notes, updated_at = now()
                WHERE id = :id
                """)
                .param("id", id).param("name", name).param("destination", destination).param("start", start)
                .param("end", end).param("budget", budget).param("currency", currency).param("notes", notes)
                .update();
    }

    public void touch(UUID tripId) {
        jdbc.sql("UPDATE trip SET updated_at = now() WHERE id = :id").param("id", tripId).update();
    }

    public void delete(UUID id) {
        jdbc.sql("DELETE FROM trip WHERE id = :id").param("id", id).update();
    }

    // ---- members ------------------------------------------------------------

    public List<MemberRow> members(UUID tripId) {
        return jdbc.sql("""
                SELECT u.id AS user_id, u.handle, u.display_name, m.role FROM trip_member m
                JOIN app_user u ON u.id = m.user_id WHERE m.trip_id = :trip
                ORDER BY m.role DESC, m.added_at
                """)
                .param("trip", tripId).query(MemberRow.class).list();
    }

    public void addMember(UUID tripId, UUID userId, String role) {
        jdbc.sql("INSERT INTO trip_member (trip_id, user_id, role) VALUES (:trip, :user, :role) ON CONFLICT DO NOTHING")
                .param("trip", tripId).param("user", userId).param("role", role).update();
    }

    public void removeMember(UUID tripId, UUID userId) {
        jdbc.sql("DELETE FROM trip_member WHERE trip_id = :trip AND user_id = :user AND role <> 'OWNER'")
                .param("trip", tripId).param("user", userId).update();
    }

    // ---- itinerary ----------------------------------------------------------

    public List<ItemRow> items(UUID tripId) {
        return jdbc.sql("""
                SELECT i.id, i.place_id, i.bucket_list_item_id, i.title, i.notes, i.day_number, i.position,
                       i.start_time, i.created_by, u.handle AS created_by_handle
                FROM itinerary_item i LEFT JOIN app_user u ON u.id = i.created_by
                WHERE i.trip_id = :trip
                ORDER BY i.day_number NULLS LAST, i.start_time NULLS LAST, i.position, i.created_at
                """)
                .param("trip", tripId).query(ItemRow.class).list();
    }

    public Optional<ItemRow> item(UUID tripId, UUID itemId) {
        return items(tripId).stream().filter(i -> i.id().equals(itemId)).findFirst();
    }

    public UUID insertItem(UUID tripId, UUID placeId, UUID bucketListItemId, String title, String notes,
                           Integer dayNumber, LocalTime startTime, UUID createdBy) {
        return jdbc.sql("""
                INSERT INTO itinerary_item (trip_id, place_id, bucket_list_item_id, title, notes, day_number, position,
                                            start_time, created_by)
                VALUES (:trip, :place, :bucket, :title, :notes, :day,
                        (SELECT COALESCE(max(position), -1) + 1 FROM itinerary_item
                          WHERE trip_id = :trip AND day_number IS NOT DISTINCT FROM CAST(:day AS integer)),
                        :time, :by)
                RETURNING id
                """)
                .param("trip", tripId).param("place", placeId).param("bucket", bucketListItemId).param("title", title)
                .param("notes", notes).param("day", dayNumber).param("time", startTime).param("by", createdBy)
                .query(UUID.class).single();
    }

    public void updateItem(UUID itemId, String title, String notes, Integer dayNumber, int position, LocalTime startTime) {
        jdbc.sql("""
                UPDATE itinerary_item SET title = :title, notes = :notes, day_number = :day, position = :position,
                       start_time = :time WHERE id = :id
                """)
                .param("id", itemId).param("title", title).param("notes", notes).param("day", dayNumber)
                .param("position", position).param("time", startTime).update();
    }

    public void place(UUID itemId, Integer dayNumber, int position) {
        jdbc.sql("UPDATE itinerary_item SET day_number = :day, position = :position WHERE id = :id")
                .param("id", itemId).param("day", dayNumber).param("position", position).update();
    }

    public void deleteItem(UUID itemId) {
        jdbc.sql("DELETE FROM itinerary_item WHERE id = :id").param("id", itemId).update();
    }

    /** After the trip got shorter: items on days that no longer exist become unscheduled. */
    public void unscheduleBeyond(UUID tripId, int dayCount) {
        jdbc.sql("UPDATE itinerary_item SET day_number = NULL WHERE trip_id = :trip AND day_number > :days")
                .param("trip", tripId).param("days", dayCount).update();
    }

    // ---- expenses -----------------------------------------------------------

    public List<ExpenseRow> expenses(UUID tripId) {
        return jdbc.sql("""
                SELECT e.id, e.description, e.category, e.estimated_amount, e.actual_amount, e.spent_on,
                       u.handle AS created_by_handle
                FROM expense e LEFT JOIN app_user u ON u.id = e.created_by
                WHERE e.trip_id = :trip ORDER BY e.spent_on NULLS LAST, e.created_at
                """)
                .param("trip", tripId).query(ExpenseRow.class).list();
    }

    public UUID insertExpense(UUID tripId, String description, String category, BigDecimal estimated,
                              BigDecimal actual, LocalDate spentOn, UUID createdBy) {
        return jdbc.sql("""
                INSERT INTO expense (trip_id, description, category, estimated_amount, actual_amount, spent_on, created_by)
                VALUES (:trip, :description, :category, :estimated, :actual, :spent, :by) RETURNING id
                """)
                .param("trip", tripId).param("description", description).param("category", category)
                .param("estimated", estimated).param("actual", actual).param("spent", spentOn).param("by", createdBy)
                .query(UUID.class).single();
    }

    public int updateExpense(UUID tripId, UUID expenseId, String description, String category, BigDecimal estimated,
                             BigDecimal actual, LocalDate spentOn) {
        return jdbc.sql("""
                UPDATE expense SET description = :description, category = :category, estimated_amount = :estimated,
                       actual_amount = :actual, spent_on = :spent WHERE id = :id AND trip_id = :trip
                """)
                .param("id", expenseId).param("trip", tripId).param("description", description)
                .param("category", category).param("estimated", estimated).param("actual", actual)
                .param("spent", spentOn).update();
    }

    public int deleteExpense(UUID tripId, UUID expenseId) {
        return jdbc.sql("DELETE FROM expense WHERE id = :id AND trip_id = :trip")
                .param("id", expenseId).param("trip", tripId).update();
    }
}
