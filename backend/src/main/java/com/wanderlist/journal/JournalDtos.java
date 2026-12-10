package com.wanderlist.journal;

import com.wanderlist.place.PlaceDtos.PlaceSummary;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class JournalDtos {

    private JournalDtos() {}

    public record Photo(UUID id, String url) {
        public static Photo of(UUID id) {
            return new Photo(id, "/api/v1/photos/" + id);
        }
    }

    /** A private journal entry. {@code reviewId} is set once it was published as a review. */
    public record Visit(
            UUID id, UUID itemId, String itemTitle, PlaceSummary place, LocalDate visitedOn, Integer rating,
            String notes, List<Photo> photos, UUID reviewId, OffsetDateTime createdAt) {
    }

    public record VisitRequest(
            @NotNull(message = "When did you go?") @PastOrPresent(message = "Visits can't be in the future.") LocalDate visitedOn,
            @Min(value = 1, message = "Rate 1 to 5.") @Max(value = 5, message = "Rate 1 to 5.") Integer rating,
            @Size(max = 10000, message = "Notes are too long.") String notes) {
    }

    public record Author(String handle, String displayName) {}

    public record Review(
            UUID id, PlaceSummary place, int rating, String body, LocalDate visitedOn, Author author,
            List<Photo> photos, boolean mine, OffsetDateTime createdAt) {
    }

    /** Publish a review; with {@code visitId} it is based on (and linked to) one of your visits. */
    public record ReviewRequest(
            @NotNull(message = "Choose a place.") UUID placeId,
            UUID visitId,
            @NotNull(message = "Give a rating.") @Min(value = 1, message = "Rate 1 to 5.") @Max(value = 5, message = "Rate 1 to 5.") Integer rating,
            @NotBlank(message = "Write a few words.") @Size(max = 5000, message = "Reviews are at most 5000 characters.") String body,
            @PastOrPresent(message = "Visits can't be in the future.") LocalDate visitedOn,
            Boolean includePhotos) {
    }

    public record UpdateReviewRequest(
            @Min(value = 1, message = "Rate 1 to 5.") @Max(value = 5, message = "Rate 1 to 5.") Integer rating,
            @Size(min = 1, max = 5000, message = "Reviews are 1 to 5000 characters.") String body) {
    }
}
