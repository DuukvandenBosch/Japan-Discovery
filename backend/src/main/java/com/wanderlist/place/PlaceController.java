package com.wanderlist.place;

import com.wanderlist.auth.AuthenticatedUser;
import com.wanderlist.place.PlaceDtos.Category;
import com.wanderlist.place.PlaceDtos.PlaceDetail;
import com.wanderlist.place.PlaceDtos.PlaceSummary;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public discovery endpoints. A signed-in caller additionally sees what they have saved. */
@RestController
@RequestMapping("/api/v1")
public class PlaceController {

    private final PlaceService places;
    private final JdbcClient jdbc;

    public PlaceController(PlaceService places, JdbcClient jdbc) {
        this.places = places;
        this.jdbc = jdbc;
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return jdbc.sql("SELECT id, slug, name FROM category ORDER BY sort_order").query(Category.class).list();
    }

    @GetMapping("/places/provider")
    public Map<String, String> provider() {
        return Map.of("provider", places.providerId());
    }

    @GetMapping("/places/search")
    public List<PlaceSummary> search(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                     @RequestParam(required = false) @DecimalMin("-90") @DecimalMax("90") Double lat,
                                     @RequestParam(required = false) @DecimalMin("-180") @DecimalMax("180") Double lng,
                                     @RequestParam(required = false) @Min(1) @Max(6) Integer category,
                                     @AuthenticationPrincipal AuthenticatedUser viewer) {
        if ((lat == null) != (lng == null)) {
            throw new IllegalArgumentException("Give both lat and lng, or neither.");
        }
        return places.search(q, lat, lng, category, viewerId(viewer));
    }

    @GetMapping("/places/nearby")
    public List<PlaceSummary> nearby(@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
                                     @RequestParam @DecimalMin("-180") @DecimalMax("180") double lng,
                                     @RequestParam(defaultValue = "3000") @Min(100) @Max(50000) int radius,
                                     @RequestParam(required = false) @Min(1) @Max(6) Integer category,
                                     @AuthenticationPrincipal AuthenticatedUser viewer) {
        return places.nearby(lat, lng, radius, category, viewerId(viewer));
    }

    @GetMapping("/places/popular")
    public List<PlaceSummary> popular(@RequestParam(required = false) @Min(1) @Max(6) Integer category,
                                      @AuthenticationPrincipal AuthenticatedUser viewer) {
        return places.popular(category, viewerId(viewer));
    }

    @GetMapping("/places/{id}")
    public PlaceDetail detail(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser viewer) {
        return places.detail(id, viewerId(viewer));
    }

    /** Redirects to the photo; provider keys never reach the browser. */
    @GetMapping("/places/{id}/photo")
    public ResponseEntity<Void> photo(@PathVariable UUID id) {
        return places.photo(id)
                .<ResponseEntity<Void>>map(uri -> ResponseEntity.status(HttpStatus.FOUND)
                        .location(uri)
                        .cacheControl(CacheControl.maxAge(java.time.Duration.ofMinutes(30)).cachePublic())
                        .build())
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    static UUID viewerId(AuthenticatedUser viewer) {
        return viewer == null ? null : viewer.id();
    }
}
