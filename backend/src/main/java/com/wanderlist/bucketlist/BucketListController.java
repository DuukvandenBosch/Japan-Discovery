package com.wanderlist.bucketlist;

import com.wanderlist.auth.AuthenticatedUser;
import com.wanderlist.bucketlist.BucketListDtos.BucketItem;
import com.wanderlist.bucketlist.BucketListDtos.CreateItemRequest;
import com.wanderlist.bucketlist.BucketListDtos.Stats;
import com.wanderlist.bucketlist.BucketListDtos.TagCount;
import com.wanderlist.bucketlist.BucketListDtos.UpdateItemRequest;
import com.wanderlist.bucketlist.BucketListRepository.Filter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's own bucket list. Every query is scoped to the caller. */
@RestController
@RequestMapping("/api/v1/bucket-list")
public class BucketListController {

    private final BucketListService service;
    private final BucketListRepository repository;

    public BucketListController(BucketListService service, BucketListRepository repository) {
        this.service = service;
        this.repository = repository;
    }

    @GetMapping
    public List<BucketItem> list(@AuthenticationPrincipal AuthenticatedUser me,
                                 @RequestParam(required = false) @Pattern(regexp = BucketListDtos.STATUS_PATTERN) String status,
                                 @RequestParam(required = false) @Min(1) @Max(6) Integer category,
                                 @RequestParam(required = false) @Size(max = 40) String tag,
                                 @RequestParam(required = false) @Size(max = 200) String q,
                                 @RequestParam(required = false) @Pattern(regexp = "recent|priority|title") String sort) {
        return service.list(me.id(), new Filter(status, category, tag, q, sort));
    }

    @GetMapping("/stats")
    public Stats stats(@AuthenticationPrincipal AuthenticatedUser me) {
        return repository.stats(me.id());
    }

    @GetMapping("/tags")
    public List<TagCount> tags(@AuthenticationPrincipal AuthenticatedUser me) {
        return repository.tagCounts(me.id());
    }

    @GetMapping("/{id}")
    public BucketItem get(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        return service.get(me.id(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BucketItem create(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody CreateItemRequest body) {
        return service.create(me.id(), body);
    }

    @PatchMapping("/{id}")
    public BucketItem update(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                             @Valid @RequestBody UpdateItemRequest body) {
        return service.update(me.id(), id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        service.delete(me.id(), id);
    }
}
