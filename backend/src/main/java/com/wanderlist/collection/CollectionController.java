package com.wanderlist.collection;

import com.wanderlist.auth.AuthenticatedUser;
import com.wanderlist.collection.CollectionDtos.AddEntryRequest;
import com.wanderlist.collection.CollectionDtos.CollectionDetail;
import com.wanderlist.collection.CollectionDtos.CollectionSummary;
import com.wanderlist.collection.CollectionDtos.CreateCollectionRequest;
import com.wanderlist.collection.CollectionDtos.ReorderRequest;
import com.wanderlist.collection.CollectionDtos.UpdateCollectionRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/collections")
public class CollectionController {

    private final CollectionService service;

    public CollectionController(CollectionService service) {
        this.service = service;
    }

    @GetMapping
    public List<CollectionSummary> mine(@AuthenticationPrincipal AuthenticatedUser me) {
        return service.mine(me.id());
    }

    /** Public endpoint: private collections answer 404 to anyone but their owner. */
    @GetMapping("/{id}")
    public CollectionDetail view(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser viewer) {
        return service.view(id, viewer == null ? null : viewer.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CollectionSummary create(@AuthenticationPrincipal AuthenticatedUser me,
                                    @Valid @RequestBody CreateCollectionRequest body) {
        return service.create(me.id(), body);
    }

    @PatchMapping("/{id}")
    public CollectionSummary update(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                    @Valid @RequestBody UpdateCollectionRequest body) {
        return service.update(me.id(), id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        service.delete(me.id(), id);
    }

    @PostMapping("/{id}/items")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addItem(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                        @Valid @RequestBody AddEntryRequest body) {
        service.addItem(me.id(), id, body.itemId());
    }

    @DeleteMapping("/{id}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                           @PathVariable UUID itemId) {
        service.removeItem(me.id(), id, itemId);
    }

    @PutMapping("/{id}/items/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorder(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                        @Valid @RequestBody ReorderRequest body) {
        service.reorder(me.id(), id, body.itemIds());
    }
}
