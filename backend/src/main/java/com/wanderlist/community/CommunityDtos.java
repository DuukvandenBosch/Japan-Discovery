package com.wanderlist.community;

import com.wanderlist.collection.CollectionDtos.CollectionSummary;
import com.wanderlist.journal.JournalDtos.Review;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class CommunityDtos {

    private CommunityDtos() {}

    public record Suggestion(
            UUID id, String name, String description, Integer categoryId, String address, Double lat, Double lng,
            String status, String suggestedByHandle, String suggestedByName, OffsetDateTime createdAt) {
    }

    public record SuggestionRequest(
            @NotBlank(message = "Name the place.") @Size(max = 200, message = "Name is too long.") String name,
            @Size(max = 2000, message = "Description is too long.") String description,
            @NotNull(message = "Choose a category.") @Min(1) @Max(6) Integer categoryId,
            @Size(max = 500, message = "Address is too long.") String address,
            @DecimalMin("-90") @DecimalMax("90") Double lat,
            @DecimalMin("-180") @DecimalMax("180") Double lng) {
    }

    public record ProfileStats(long saved, long visited, long reviews, long publicCollections) {}

    public record PublicProfile(
            String handle, String displayName, String bio, OffsetDateTime joinedAt, boolean mine,
            boolean profilePublic, ProfileStats stats, List<CollectionSummary> collections, List<Review> reviews) {
    }

    public record UpdateProfileRequest(
            @Size(min = 1, max = 80, message = "Name must be 1 to 80 characters.") String displayName,
            @Size(max = 300, message = "Bio is at most 300 characters.") String bio,
            Boolean profilePublic) {
    }
}
