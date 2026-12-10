package com.wanderlist.bucketlist;

import com.wanderlist.place.PlaceDtos.PlaceSummary;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** API shapes of the bucket list. These are private: only ever returned to the owner. */
public final class BucketListDtos {

    private BucketListDtos() {}

    public static final String STATUS_PATTERN = "WANT|PLANNED|VISITED";

    public record BucketItem(
            UUID id, String title, String notes, Integer categoryId, int priority, String status,
            OffsetDateTime createdAt, OffsetDateTime updatedAt, PlaceSummary place, List<String> tags,
            List<UUID> collectionIds, int visitCount, LocalDate lastVisitedOn) {
    }

    public record CreateItemRequest(
            UUID placeId,
            @Size(max = 200, message = "Title is too long.") String title,
            @Size(max = 5000, message = "Notes are too long.") String notes,
            @Min(1) @Max(6) Integer categoryId,
            @Min(value = 1, message = "Priority is 1 to 3.") @Max(value = 3, message = "Priority is 1 to 3.") Integer priority,
            @Pattern(regexp = STATUS_PATTERN, message = "Unknown status.") String status,
            @Size(max = 20, message = "Use at most 20 tags.") List<@Size(max = 40, message = "Tags are at most 40 characters.") String> tags) {
    }

    /** Partial update: null fields are left unchanged. */
    public record UpdateItemRequest(
            @Size(min = 1, max = 200, message = "Title must be 1 to 200 characters.") String title,
            @Size(max = 5000, message = "Notes are too long.") String notes,
            @Min(1) @Max(6) Integer categoryId,
            @Min(value = 1, message = "Priority is 1 to 3.") @Max(value = 3, message = "Priority is 1 to 3.") Integer priority,
            @Pattern(regexp = STATUS_PATTERN, message = "Unknown status.") String status,
            @Size(max = 20, message = "Use at most 20 tags.") List<@Size(max = 40, message = "Tags are at most 40 characters.") String> tags) {
    }

    public record TagCount(String name, long count) {}

    public record Stats(long total, long want, long planned, long visited) {}
}
