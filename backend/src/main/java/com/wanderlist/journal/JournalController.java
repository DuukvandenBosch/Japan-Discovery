package com.wanderlist.journal;

import com.wanderlist.auth.AuthenticatedUser;
import com.wanderlist.journal.JournalDtos.Photo;
import com.wanderlist.journal.JournalDtos.Review;
import com.wanderlist.journal.JournalDtos.ReviewRequest;
import com.wanderlist.journal.JournalDtos.UpdateReviewRequest;
import com.wanderlist.journal.JournalDtos.Visit;
import com.wanderlist.journal.JournalDtos.VisitRequest;
import com.wanderlist.journal.JournalRepository.PhotoRow;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class JournalController {

    private final JournalService journal;
    private final PhotoStorage storage;

    public JournalController(JournalService journal, PhotoStorage storage) {
        this.journal = journal;
        this.storage = storage;
    }

    // ---- visits (private) ---------------------------------------------------

    @GetMapping("/visits")
    public List<Visit> history(@AuthenticationPrincipal AuthenticatedUser me) {
        return journal.history(me.id());
    }

    @GetMapping("/bucket-list/{itemId}/visits")
    public List<Visit> visits(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID itemId) {
        return journal.visitsForItem(me.id(), itemId);
    }

    @PostMapping("/bucket-list/{itemId}/visits")
    @ResponseStatus(HttpStatus.CREATED)
    public Visit addVisit(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID itemId,
                          @Valid @RequestBody VisitRequest body) {
        return journal.addVisit(me.id(), itemId, body);
    }

    @PutMapping("/visits/{id}")
    public Visit updateVisit(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                             @Valid @RequestBody VisitRequest body) {
        return journal.updateVisit(me.id(), id, body);
    }

    @DeleteMapping("/visits/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVisit(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        journal.deleteVisit(me.id(), id);
    }

    // ---- photos -------------------------------------------------------------

    @PostMapping(value = "/visits/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Photo upload(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                        @RequestParam("file") MultipartFile file) {
        return journal.addPhoto(me.id(), id, file);
    }

    /** Public endpoint; private photos answer 404 to anyone but their owner. */
    @GetMapping("/photos/{id}")
    public ResponseEntity<Resource> photo(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser viewer) {
        PhotoRow photo = journal.readablePhoto(id, viewer == null ? null : viewer.id());
        CacheControl cache = photo.reviewId() != null
                ? CacheControl.maxAge(Duration.ofHours(1)).cachePublic()
                : CacheControl.maxAge(Duration.ofHours(1)).cachePrivate();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(cache)
                .body(new FileSystemResource(storage.resolve(photo.storageKey())));
    }

    @DeleteMapping("/photos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePhoto(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        journal.deletePhoto(me.id(), id);
    }

    // ---- reviews (public) ---------------------------------------------------

    @GetMapping("/places/{placeId}/reviews")
    public List<Review> placeReviews(@PathVariable UUID placeId, @AuthenticationPrincipal AuthenticatedUser viewer) {
        return journal.reviewsForPlace(placeId, viewer == null ? null : viewer.id());
    }

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Review publish(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody ReviewRequest body) {
        return journal.publish(me.id(), body);
    }

    @PatchMapping("/reviews/{id}")
    public Review updateReview(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                               @Valid @RequestBody UpdateReviewRequest body) {
        return journal.updateReview(me.id(), id, body);
    }

    @DeleteMapping("/reviews/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        journal.deleteReview(me.id(), id);
    }
}
