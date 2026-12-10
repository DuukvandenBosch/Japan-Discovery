package com.wanderlist.community;

import com.wanderlist.collection.CollectionService;
import com.wanderlist.common.NotFoundException;
import com.wanderlist.community.CommunityDtos.ProfileStats;
import com.wanderlist.community.CommunityDtos.PublicProfile;
import com.wanderlist.community.CommunityDtos.Suggestion;
import com.wanderlist.community.CommunityDtos.SuggestionRequest;
import com.wanderlist.community.CommunityDtos.UpdateProfileRequest;
import com.wanderlist.journal.JournalService;
import com.wanderlist.user.User;
import com.wanderlist.user.UserRepository;
import com.wanderlist.user.UserService;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommunityService {

    private final JdbcClient jdbc;
    private final UserRepository users;
    private final CollectionService collections;
    private final JournalService journal;

    public CommunityService(JdbcClient jdbc, UserRepository users, CollectionService collections, JournalService journal) {
        this.jdbc = jdbc;
        this.users = users;
        this.collections = collections;
        this.journal = journal;
    }

    // ---- suggestions --------------------------------------------------------

    @Transactional
    public Suggestion suggest(UUID userId, SuggestionRequest r) {
        if ((r.lat() == null) != (r.lng() == null)) {
            throw new IllegalArgumentException("Give both latitude and longitude, or neither.");
        }
        UUID id = jdbc.sql("""
                INSERT INTO suggestion (user_id, name, description, category_id, address, lat, lng)
                VALUES (:user, :name, :description, :category, :address, :lat, :lng) RETURNING id
                """)
                .param("user", userId).param("name", r.name().trim())
                .param("description", Objects.requireNonNullElse(r.description(), "").trim())
                .param("category", r.categoryId()).param("address", Objects.requireNonNullElse(r.address(), "").trim())
                .param("lat", r.lat()).param("lng", r.lng())
                .query(UUID.class).single();
        return suggestions("s.id = :id", id).getFirst();
    }

    @Transactional(readOnly = true)
    public List<Suggestion> recentSuggestions() {
        return suggestions("s.status = 'OPEN' AND u.profile_public", null);
    }

    private List<Suggestion> suggestions(String where, UUID id) {
        var spec = jdbc.sql("""
                SELECT s.id, s.name, s.description, s.category_id, s.address, s.lat, s.lng, s.status,
                       u.handle AS suggested_by_handle, u.display_name AS suggested_by_name, s.created_at
                FROM suggestion s JOIN app_user u ON u.id = s.user_id
                WHERE\s""" + where + " ORDER BY s.created_at DESC LIMIT 60");
        if (id != null) {
            spec = spec.param("id", id);
        }
        return spec.query(Suggestion.class).list();
    }

    // ---- profiles -----------------------------------------------------------

    /** A public profile. Private profiles are only visible to their owner (404 for everyone else). */
    @Transactional(readOnly = true)
    public PublicProfile profile(String handle, UUID viewerId) {
        User user = users.findByHandle(UserService.normalizeHandle(handle))
                .filter(u -> u.isProfilePublic() || u.getId().equals(viewerId))
                .orElseThrow(() -> new NotFoundException("Traveller not found."));
        UUID id = user.getId();
        ProfileStats stats = jdbc.sql("""
                SELECT (SELECT count(*) FROM bucket_list_item WHERE user_id = :id) AS saved,
                       (SELECT count(*) FROM bucket_list_item WHERE user_id = :id AND status = 'VISITED') AS visited,
                       (SELECT count(*) FROM review WHERE user_id = :id) AS reviews,
                       (SELECT count(*) FROM collection WHERE owner_id = :id AND visibility = 'PUBLIC') AS public_collections
                """).param("id", id).query(ProfileStats.class).single();
        return new PublicProfile(user.getHandle(), user.getDisplayName(), user.getBio(),
                user.getCreatedAt().atOffset(ZoneOffset.UTC), id.equals(viewerId), user.isProfilePublic(), stats,
                collections.publicCollectionsOf(id), journal.reviewsBy(id, viewerId, 30));
    }

    @Transactional
    public User updateProfile(UUID userId, UpdateProfileRequest r) {
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found."));
        user.updateProfile(
                r.displayName() == null ? user.getDisplayName() : r.displayName().trim(),
                r.bio() == null ? user.getBio() : r.bio().trim(),
                r.profilePublic() == null ? user.isProfilePublic() : r.profilePublic());
        return users.saveAndFlush(user);
    }
}
