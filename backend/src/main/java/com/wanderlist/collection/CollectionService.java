package com.wanderlist.collection;

import com.wanderlist.bucketlist.BucketListDtos.BucketItem;
import com.wanderlist.bucketlist.BucketListRepository;
import com.wanderlist.bucketlist.BucketListRepository.ItemRow;
import com.wanderlist.bucketlist.BucketListService;
import com.wanderlist.collection.CollectionDtos.CollectionDetail;
import com.wanderlist.collection.CollectionDtos.CollectionEntry;
import com.wanderlist.collection.CollectionDtos.CollectionSummary;
import com.wanderlist.collection.CollectionDtos.CreateCollectionRequest;
import com.wanderlist.collection.CollectionDtos.Owner;
import com.wanderlist.collection.CollectionDtos.UpdateCollectionRequest;
import com.wanderlist.collection.CollectionRepository.CollectionRow;
import com.wanderlist.common.NotFoundException;
import com.wanderlist.place.PlaceDtos.PlaceSummary;
import com.wanderlist.place.PlaceRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Collections. Visibility is enforced here: PRIVATE collections exist only for their owner
 * (everyone else gets 404); LINK and PUBLIC ones can be read by anyone, without private fields.
 */
@Service
public class CollectionService {

    private final CollectionRepository collections;
    private final BucketListService bucketList;
    private final BucketListRepository items;
    private final PlaceRepository places;

    public CollectionService(CollectionRepository collections, BucketListService bucketList,
                             BucketListRepository items, PlaceRepository places) {
        this.collections = collections;
        this.bucketList = bucketList;
        this.items = items;
        this.places = places;
    }

    @Transactional(readOnly = true)
    public List<CollectionSummary> mine(UUID userId) {
        return collections.listByOwner(userId).stream().map(CollectionService::summary).toList();
    }

    @Transactional(readOnly = true)
    public CollectionDetail view(UUID collectionId, UUID viewerId) {
        CollectionRow row = visible(collectionId, viewerId);
        boolean mine = row.ownerId().equals(viewerId);
        List<UUID> ids = collections.itemIds(collectionId);
        List<ItemRow> rows = new ArrayList<>();
        for (UUID id : ids) {
            items.findOwned(id, row.ownerId()).ifPresent(rows::add);
        }
        List<BucketItem> full = bucketList.toDtos(rows);
        // For visitors, "saved" markers refer to the visitor's own bucket list, not the owner's.
        Map<UUID, UUID> viewerSaved = mine ? Map.of() : places.savedItemIds(viewerId,
                full.stream().filter(i -> i.place() != null).map(i -> i.place().id()).toList());

        List<CollectionEntry> entries = full.stream().map(item -> {
            PlaceSummary place = item.place();
            if (place != null && !mine) {
                place = withSaved(place, viewerSaved.get(place.id()));
            }
            return new CollectionEntry(item.id(), item.title(), item.categoryId(), place,
                    mine ? item.notes() : null, mine ? item.status() : null);
        }).toList();
        return new CollectionDetail(summary(row), mine, entries);
    }

    @Transactional
    public CollectionSummary create(UUID userId, CreateCollectionRequest request) {
        UUID id = collections.insert(userId, request.name().trim(), Objects.requireNonNullElse(request.description(), ""),
                blankToNull(request.coverUrl()), Objects.requireNonNullElse(request.visibility(), "PRIVATE"));
        return summary(collections.find(id).orElseThrow());
    }

    @Transactional
    public CollectionSummary update(UUID userId, UUID id, UpdateCollectionRequest request) {
        CollectionRow row = owned(id, userId);
        collections.update(id,
                request.name() == null ? row.name() : request.name().trim(),
                request.description() == null ? row.description() : request.description(),
                request.coverUrl() == null ? row.coverUrl() : blankToNull(request.coverUrl()),
                request.visibility() == null ? row.visibility() : request.visibility());
        return summary(collections.find(id).orElseThrow());
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        owned(id, userId);
        collections.delete(id);
    }

    @Transactional
    public void addItem(UUID userId, UUID id, UUID itemId) {
        owned(id, userId);
        bucketList.owned(userId, itemId);
        collections.addItem(id, itemId);
    }

    @Transactional
    public void removeItem(UUID userId, UUID id, UUID itemId) {
        owned(id, userId);
        collections.removeItem(id, itemId);
    }

    @Transactional
    public void reorder(UUID userId, UUID id, List<UUID> itemIds) {
        owned(id, userId);
        List<UUID> current = collections.itemIds(id);
        if (itemIds.size() != current.size() || !new HashSet<>(itemIds).equals(new HashSet<>(current))) {
            throw new IllegalArgumentException("The new order must contain exactly the collection's items.");
        }
        for (int i = 0; i < itemIds.size(); i++) {
            collections.setPosition(id, itemIds.get(i), i);
        }
        collections.touch(id);
    }

    @Transactional(readOnly = true)
    public List<CollectionSummary> publicCollections(String query) {
        return collections.listPublic(query, 60).stream().map(CollectionService::summary).toList();
    }

    @Transactional(readOnly = true)
    public List<CollectionSummary> publicCollectionsOf(UUID ownerId) {
        return collections.listPublicByOwner(ownerId).stream().map(CollectionService::summary).toList();
    }

    private CollectionRow owned(UUID id, UUID userId) {
        return collections.find(id).filter(c -> c.ownerId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Collection not found."));
    }

    private CollectionRow visible(UUID id, UUID viewerId) {
        return collections.find(id)
                .filter(c -> !c.visibility().equals("PRIVATE") || c.ownerId().equals(viewerId))
                .orElseThrow(() -> new NotFoundException("Collection not found."));
    }

    static CollectionSummary summary(CollectionRow row) {
        String cover = row.coverUrl() != null ? row.coverUrl()
                : row.firstPlaceHasPhoto() ? "/api/v1/places/" + row.firstPlaceId() + "/photo" : null;
        return new CollectionSummary(row.id(), row.name(), row.description(), cover, row.visibility(),
                row.itemCount(), new Owner(row.ownerHandle(), row.ownerDisplayName()), row.updatedAt());
    }

    private static PlaceSummary withSaved(PlaceSummary p, UUID savedItemId) {
        return new PlaceSummary(p.id(), p.name(), p.address(), p.lat(), p.lng(), p.categoryId(), p.rating(),
                p.ratingCount(), p.priceLevel(), p.photoUrl(), p.provider(), savedItemId);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
