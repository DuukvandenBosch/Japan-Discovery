package com.wanderlist.collection;

import com.wanderlist.place.PlaceDtos.PlaceSummary;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class CollectionDtos {

    private CollectionDtos() {}

    static final String VISIBILITY = "PRIVATE|LINK|PUBLIC";
    static final String HTTPS_URL = "^$|^https://\\S{1,990}$";

    public record Owner(String handle, String displayName) {}

    public record CollectionSummary(
            UUID id, String name, String description, String coverUrl, String visibility, int itemCount,
            Owner owner, OffsetDateTime updatedAt) {
    }

    /**
     * One entry of a collection. {@code notes} and {@code status} are the owner's private data and are
     * null for everyone else.
     */
    public record CollectionEntry(
            UUID itemId, String title, Integer categoryId, PlaceSummary place, String notes, String status) {
    }

    public record CollectionDetail(CollectionSummary collection, boolean mine, List<CollectionEntry> entries) {}

    public record CreateCollectionRequest(
            @NotBlank(message = "Give the collection a name.") @Size(max = 120, message = "Name is too long.") String name,
            @Size(max = 2000, message = "Description is too long.") String description,
            @Pattern(regexp = HTTPS_URL, message = "Use an https:// image link.") String coverUrl,
            @Pattern(regexp = VISIBILITY, message = "Unknown visibility.") String visibility) {
    }

    public record UpdateCollectionRequest(
            @Size(min = 1, max = 120, message = "Name must be 1 to 120 characters.") String name,
            @Size(max = 2000, message = "Description is too long.") String description,
            @Pattern(regexp = HTTPS_URL, message = "Use an https:// image link.") String coverUrl,
            @Pattern(regexp = VISIBILITY, message = "Unknown visibility.") String visibility) {
    }

    public record AddEntryRequest(@NotNull(message = "Choose an item.") UUID itemId) {}

    public record ReorderRequest(@NotNull @Size(max = 1000) List<@NotNull UUID> itemIds) {}
}
