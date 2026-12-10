package com.wanderlist.journal;

import com.wanderlist.bucketlist.BucketListRepository;
import com.wanderlist.bucketlist.BucketListRepository.ItemRow;
import com.wanderlist.bucketlist.BucketListService;
import com.wanderlist.common.ConflictException;
import com.wanderlist.common.NotFoundException;
import com.wanderlist.journal.JournalDtos.Author;
import com.wanderlist.journal.JournalDtos.Photo;
import com.wanderlist.journal.JournalDtos.Review;
import com.wanderlist.journal.JournalDtos.ReviewRequest;
import com.wanderlist.journal.JournalDtos.UpdateReviewRequest;
import com.wanderlist.journal.JournalDtos.Visit;
import com.wanderlist.journal.JournalDtos.VisitRequest;
import com.wanderlist.journal.JournalRepository.PhotoRow;
import com.wanderlist.journal.JournalRepository.ReviewRow;
import com.wanderlist.journal.JournalRepository.VisitRow;
import com.wanderlist.place.PlaceDtos.PlaceSummary;
import com.wanderlist.place.PlaceRepository;
import com.wanderlist.place.PlaceRepository.PlaceRow;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Visits and photos are private to their owner; reviews (and their photos) are public. */
@Service
public class JournalService {

    private static final int MAX_PHOTOS_PER_VISIT = 12;

    private final JournalRepository journal;
    private final BucketListService bucketList;
    private final BucketListRepository items;
    private final PlaceRepository places;
    private final PhotoStorage storage;

    public JournalService(JournalRepository journal, BucketListService bucketList, BucketListRepository items,
                          PlaceRepository places, PhotoStorage storage) {
        this.journal = journal;
        this.bucketList = bucketList;
        this.items = items;
        this.places = places;
        this.storage = storage;
    }

    // ---- visits -------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Visit> visitsForItem(UUID userId, UUID itemId) {
        bucketList.owned(userId, itemId);
        return toVisits(journal.visitsForItem(itemId, userId), userId);
    }

    @Transactional(readOnly = true)
    public List<Visit> history(UUID userId) {
        return toVisits(journal.visitsOf(userId), userId);
    }

    @Transactional
    public Visit addVisit(UUID userId, UUID itemId, VisitRequest r) {
        ItemRow item = bucketList.owned(userId, itemId);
        UUID id = journal.insertVisit(itemId, userId, r.visitedOn(), r.rating(), Objects.requireNonNullElse(r.notes(), ""));
        bucketList.advanceStatus(item, "VISITED");
        return visit(userId, id);
    }

    @Transactional
    public Visit updateVisit(UUID userId, UUID visitId, VisitRequest r) {
        owned(visitId, userId);
        journal.updateVisit(visitId, r.visitedOn(), r.rating(), Objects.requireNonNullElse(r.notes(), ""));
        return visit(userId, visitId);
    }

    /** Deleting the last visit puts the item back on the "want to visit" list. */
    @Transactional
    public void deleteVisit(UUID userId, UUID visitId) {
        VisitRow visit = owned(visitId, userId);
        List<String> keys = journal.photoKeysForVisit(visitId);
        journal.deleteVisit(visitId);
        keys.forEach(storage::delete);
        if (journal.countVisits(visit.itemId()) == 0) {
            items.findOwned(visit.itemId(), userId)
                    .filter(item -> item.status().equals("VISITED"))
                    .ifPresent(item -> items.setStatus(item.id(), "WANT"));
        }
    }

    public Visit visit(UUID userId, UUID visitId) {
        return toVisits(List.of(owned(visitId, userId)), userId).getFirst();
    }

    // ---- photos -------------------------------------------------------------

    @Transactional
    public Photo addPhoto(UUID userId, UUID visitId, MultipartFile file) {
        owned(visitId, userId);
        if (journal.countPhotos(visitId) >= MAX_PHOTOS_PER_VISIT) {
            throw new IllegalArgumentException("A visit can have at most " + MAX_PHOTOS_PER_VISIT + " photos.");
        }
        PhotoStorage.Stored stored = storage.save(file);
        try {
            return Photo.of(journal.insertPhoto(userId, visitId, stored.key(), stored.contentType(), stored.size()));
        } catch (RuntimeException e) {
            storage.delete(stored.key());
            throw e;
        }
    }

    /** A photo is visible to its owner, and to everyone once it is part of a review. */
    @Transactional(readOnly = true)
    public PhotoRow readablePhoto(UUID photoId, UUID viewerId) {
        return journal.photo(photoId)
                .filter(p -> p.reviewId() != null || p.ownerId().equals(viewerId))
                .orElseThrow(() -> new NotFoundException("Photo not found."));
    }

    @Transactional
    public void deletePhoto(UUID userId, UUID photoId) {
        PhotoRow photo = journal.photo(photoId).filter(p -> p.ownerId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Photo not found."));
        journal.deletePhoto(photoId);
        storage.delete(photo.storageKey());
    }

    // ---- reviews ------------------------------------------------------------

    @Transactional
    public Review publish(UUID userId, ReviewRequest r) {
        PlaceRow place = places.find(r.placeId()).orElseThrow(() -> new NotFoundException("Place not found."));
        if (journal.hasReview(place.id(), userId)) {
            throw new ConflictException("You already reviewed this place. Edit your review instead.");
        }
        VisitRow visit = null;
        if (r.visitId() != null) {
            visit = owned(r.visitId(), userId);
            if (!place.id().equals(visit.placeId())) {
                throw new IllegalArgumentException("That visit is for a different place.");
            }
        }
        UUID id = journal.insertReview(place.id(), userId, visit == null ? null : visit.id(), r.rating(),
                r.body().trim(), r.visitedOn() != null ? r.visitedOn() : visit == null ? null : visit.visitedOn());
        if (visit != null && Boolean.TRUE.equals(r.includePhotos())) {
            journal.attachVisitPhotosToReview(visit.id(), id);
        }
        return review(id, userId);
    }

    @Transactional
    public Review updateReview(UUID userId, UUID reviewId, UpdateReviewRequest r) {
        ReviewRow row = ownedReview(reviewId, userId);
        journal.updateReview(reviewId, r.rating() == null ? row.rating() : r.rating(),
                r.body() == null ? row.body() : r.body().trim());
        return review(reviewId, userId);
    }

    /** Photos of a deleted review become private journal photos again. */
    @Transactional
    public void deleteReview(UUID userId, UUID reviewId) {
        ownedReview(reviewId, userId);
        journal.deleteReview(reviewId);
    }

    @Transactional(readOnly = true)
    public List<Review> reviewsForPlace(UUID placeId, UUID viewerId) {
        return toReviews(journal.reviewsForPlace(placeId), viewerId);
    }

    @Transactional(readOnly = true)
    public List<Review> reviewsBy(UUID authorId, UUID viewerId, int limit) {
        return toReviews(journal.reviewsBy(authorId, limit), viewerId);
    }

    @Transactional(readOnly = true)
    public List<Review> recentReviews(UUID viewerId) {
        return toReviews(journal.recentReviews(40), viewerId);
    }

    public Review review(UUID reviewId, UUID viewerId) {
        return toReviews(List.of(journal.review(reviewId).orElseThrow(() -> new NotFoundException("Review not found."))),
                viewerId).getFirst();
    }

    // ---- mapping ------------------------------------------------------------

    private VisitRow owned(UUID visitId, UUID userId) {
        return journal.visit(visitId, userId).orElseThrow(() -> new NotFoundException("Visit not found."));
    }

    private ReviewRow ownedReview(UUID reviewId, UUID userId) {
        return journal.review(reviewId).filter(r -> r.userId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Review not found."));
    }

    private List<Visit> toVisits(List<VisitRow> rows, UUID userId) {
        Map<UUID, PlaceRow> placeById = placesFor(rows.stream().map(VisitRow::placeId).toList());
        Map<UUID, List<UUID>> photos = journal.photoIds("visit_id", rows.stream().map(VisitRow::id).toList());
        return rows.stream().map(v -> new Visit(v.id(), v.itemId(), v.itemTitle(),
                Optional.ofNullable(v.placeId()).map(placeById::get).map(p -> PlaceSummary.from(p, v.itemId())).orElse(null),
                v.visitedOn(), v.rating(), v.notes(),
                photos.getOrDefault(v.id(), List.of()).stream().map(Photo::of).toList(),
                v.reviewId(), v.createdAt())).toList();
    }

    private List<Review> toReviews(List<ReviewRow> rows, UUID viewerId) {
        Map<UUID, PlaceRow> placeById = placesFor(rows.stream().map(ReviewRow::placeId).toList());
        Map<UUID, UUID> saved = places.savedItemIds(viewerId, placeById.keySet());
        Map<UUID, List<UUID>> photos = journal.photoIds("review_id", rows.stream().map(ReviewRow::id).toList());
        return rows.stream().map(r -> new Review(r.id(),
                PlaceSummary.from(placeById.get(r.placeId()), saved.get(r.placeId())), r.rating(), r.body(),
                r.visitedOn(), new Author(r.authorHandle(), r.authorDisplayName()),
                photos.getOrDefault(r.id(), List.of()).stream().map(Photo::of).toList(),
                r.userId().equals(viewerId), r.createdAt())).toList();
    }

    private Map<UUID, PlaceRow> placesFor(List<UUID> ids) {
        return places.findAll(ids.stream().filter(Objects::nonNull).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(PlaceRow::id, Function.identity()));
    }
}
