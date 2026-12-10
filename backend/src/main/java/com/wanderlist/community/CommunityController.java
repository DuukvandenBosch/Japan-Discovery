package com.wanderlist.community;

import com.wanderlist.auth.AuthDtos.SessionResponse;
import com.wanderlist.auth.AuthenticatedUser;
import com.wanderlist.collection.CollectionDtos.CollectionSummary;
import com.wanderlist.collection.CollectionService;
import com.wanderlist.community.CommunityDtos.PublicProfile;
import com.wanderlist.community.CommunityDtos.Suggestion;
import com.wanderlist.community.CommunityDtos.SuggestionRequest;
import com.wanderlist.community.CommunityDtos.UpdateProfileRequest;
import com.wanderlist.journal.JournalDtos.Review;
import com.wanderlist.journal.JournalService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CommunityController {

    private final CommunityService community;
    private final CollectionService collections;
    private final JournalService journal;

    public CommunityController(CommunityService community, CollectionService collections, JournalService journal) {
        this.community = community;
        this.collections = collections;
        this.journal = journal;
    }

    @GetMapping("/community/collections")
    public List<CollectionSummary> publicCollections(@RequestParam(required = false) @Size(max = 100) String q) {
        return collections.publicCollections(q);
    }

    @GetMapping("/community/reviews")
    public List<Review> recentReviews(@AuthenticationPrincipal AuthenticatedUser viewer) {
        return journal.recentReviews(id(viewer));
    }

    @GetMapping("/community/suggestions")
    public List<Suggestion> suggestions() {
        return community.recentSuggestions();
    }

    @PostMapping("/suggestions")
    @ResponseStatus(HttpStatus.CREATED)
    public Suggestion suggest(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody SuggestionRequest body) {
        return community.suggest(me.id(), body);
    }

    @GetMapping("/users/{handle}")
    public PublicProfile profile(@PathVariable @Size(max = 30) String handle,
                                 @AuthenticationPrincipal AuthenticatedUser viewer) {
        return community.profile(handle, id(viewer));
    }

    @PatchMapping("/me/profile")
    public SessionResponse updateProfile(@AuthenticationPrincipal AuthenticatedUser me,
                                         @Valid @RequestBody UpdateProfileRequest body) {
        return SessionResponse.of(community.updateProfile(me.id(), body));
    }

    private static UUID id(AuthenticatedUser viewer) {
        return viewer == null ? null : viewer.id();
    }
}
