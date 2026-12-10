package com.wanderlist.bucketlist;

import com.wanderlist.bucketlist.BucketListDtos.BucketItem;
import com.wanderlist.bucketlist.BucketListDtos.CreateItemRequest;
import com.wanderlist.bucketlist.BucketListDtos.UpdateItemRequest;
import com.wanderlist.bucketlist.BucketListRepository.Filter;
import com.wanderlist.bucketlist.BucketListRepository.ItemRow;
import com.wanderlist.bucketlist.BucketListRepository.VisitSummary;
import com.wanderlist.common.ConflictException;
import com.wanderlist.common.NotFoundException;
import com.wanderlist.place.PlaceDtos.PlaceSummary;
import com.wanderlist.place.PlaceRepository;
import com.wanderlist.place.PlaceRepository.PlaceRow;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BucketListService {

    private final BucketListRepository items;
    private final PlaceRepository places;

    public BucketListService(BucketListRepository items, PlaceRepository places) {
        this.items = items;
        this.places = places;
    }

    @Transactional(readOnly = true)
    public List<BucketItem> list(UUID userId, Filter filter) {
        return toDtos(items.list(userId, filter));
    }

    @Transactional(readOnly = true)
    public BucketItem get(UUID userId, UUID itemId) {
        return toDtos(List.of(owned(userId, itemId))).getFirst();
    }

    /** The item, or 404 if it does not exist or belongs to someone else. */
    public ItemRow owned(UUID userId, UUID itemId) {
        return items.findOwned(itemId, userId).orElseThrow(() -> new NotFoundException("Bucket list item not found."));
    }

    @Transactional
    public BucketItem create(UUID userId, CreateItemRequest request) {
        String title = blankToNull(request.title());
        Integer categoryId = request.categoryId();
        if (request.placeId() != null) {
            PlaceRow place = places.find(request.placeId()).orElseThrow(() -> new NotFoundException("Place not found."));
            if (items.findIdByPlace(userId, place.id()).isPresent()) {
                throw new ConflictException("This place is already on your bucket list.");
            }
            title = title == null ? truncate(place.name(), 200) : title;
            categoryId = categoryId == null ? place.categoryId() : categoryId;
        } else if (title == null) {
            throw new IllegalArgumentException("Give your bucket list item a title.");
        }
        UUID id = items.insert(userId, request.placeId(), title, Objects.requireNonNullElse(request.notes(), ""),
                categoryId, Objects.requireNonNullElse(request.priority(), 2),
                Objects.requireNonNullElse(request.status(), "WANT"));
        if (request.tags() != null) {
            items.replaceTags(userId, id, normalizeTags(request.tags()));
        }
        return get(userId, id);
    }

    @Transactional
    public BucketItem update(UUID userId, UUID itemId, UpdateItemRequest request) {
        ItemRow row = owned(userId, itemId);
        items.update(itemId,
                request.title() == null ? row.title() : request.title().trim(),
                request.notes() == null ? row.notes() : request.notes(),
                request.categoryId() == null ? row.categoryId() : request.categoryId(),
                request.priority() == null ? row.priority() : request.priority(),
                request.status() == null ? row.status() : request.status());
        if (request.tags() != null) {
            items.replaceTags(userId, itemId, normalizeTags(request.tags()));
        }
        return get(userId, itemId);
    }

    @Transactional
    public void delete(UUID userId, UUID itemId) {
        owned(userId, itemId);
        items.delete(itemId);
    }

    /** Moves an item forward to a status, never backwards (VISITED stays VISITED). */
    public void advanceStatus(ItemRow row, String status) {
        int current = rank(row.status());
        if (rank(status) > current) {
            items.setStatus(row.id(), status);
        }
    }

    /** Builds full DTOs for many items with a fixed number of queries. */
    public List<BucketItem> toDtos(List<ItemRow> rows) {
        List<UUID> ids = rows.stream().map(ItemRow::id).toList();
        Map<UUID, PlaceRow> placeById = places.findAll(rows.stream().map(ItemRow::placeId).filter(Objects::nonNull)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(PlaceRow::id, Function.identity()));
        Map<UUID, List<String>> tags = items.tagsFor(ids);
        Map<UUID, List<UUID>> collections = items.collectionIdsFor(ids);
        Map<UUID, VisitSummary> visits = items.visitSummaries(ids);

        List<BucketItem> result = new ArrayList<>(rows.size());
        for (ItemRow row : rows) {
            PlaceRow place = row.placeId() == null ? null : placeById.get(row.placeId());
            VisitSummary visit = visits.get(row.id());
            result.add(new BucketItem(row.id(), row.title(), row.notes(), row.categoryId(), row.priority(),
                    row.status(), row.createdAt(), row.updatedAt(),
                    place == null ? null : PlaceSummary.from(place, row.id()),
                    tags.getOrDefault(row.id(), List.of()),
                    collections.getOrDefault(row.id(), List.of()),
                    visit == null ? 0 : visit.visitCount(),
                    visit == null ? null : visit.lastVisitedOn()));
        }
        return result;
    }

    static List<String> normalizeTags(List<String> raw) {
        Set<String> seen = new LinkedHashSet<>();
        List<String> result = new ArrayList<>();
        for (String tag : raw) {
            if (tag == null) {
                continue;
            }
            String clean = tag.trim().replaceAll("\\s+", " ");
            if (!clean.isEmpty() && seen.add(clean.toLowerCase(java.util.Locale.ROOT))) {
                result.add(clean.length() > 40 ? clean.substring(0, 40) : clean);
            }
        }
        return result;
    }

    private static int rank(String status) {
        return switch (status) {
            case "PLANNED" -> 1;
            case "VISITED" -> 2;
            default -> 0;
        };
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
