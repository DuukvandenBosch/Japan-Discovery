package com.wanderlist.place;

import com.wanderlist.common.NotFoundException;
import com.wanderlist.common.ServiceUnavailableException;
import com.wanderlist.common.TtlCache;
import com.wanderlist.place.PlaceDtos.PlaceDetail;
import com.wanderlist.place.PlaceDtos.PlaceSummary;
import com.wanderlist.place.PlaceRepository.PlaceRow;
import com.wanderlist.place.provider.OsmPlacesProvider;
import com.wanderlist.place.provider.PlaceCandidate;
import com.wanderlist.place.provider.PlacesProvider;
import java.net.URI;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class PlaceService {

    private static final Logger log = LoggerFactory.getLogger(PlaceService.class);
    /** Provider details older than this are refreshed when a place is opened. */
    private static final Duration DETAILS_MAX_AGE = Duration.ofDays(30);

    private final PlacesProvider provider;
    private final PlaceRepository places;
    private final TtlCache<String, List<UUID>> searchCache = new TtlCache<>(Duration.ofMinutes(10), 2_000);
    private final TtlCache<UUID, Optional<URI>> photoCache = new TtlCache<>(Duration.ofMinutes(50), 5_000);

    public PlaceService(PlacesProvider provider, PlaceRepository places) {
        this.provider = provider;
        this.places = places;
    }

    public String providerId() {
        return provider.id();
    }

    public List<PlaceSummary> search(String query, Double lat, Double lng, Integer categoryId, UUID viewerId) {
        String text = query == null ? "" : query.trim();
        if (text.isEmpty() && lat == null) {
            throw new IllegalArgumentException("Enter something to search for.");
        }
        if (text.isEmpty()) {
            return nearby(lat, lng, 5_000, categoryId, viewerId);
        }
        String key = String.join("|", "s", text.toLowerCase(Locale.ROOT), round(lat), round(lng));
        List<UUID> ids = searchCache.computeIfAbsent(key, () -> store(callProvider(() -> provider.search(text, lat, lng))));
        return summaries(ids, categoryId, viewerId);
    }

    public List<PlaceSummary> nearby(double lat, double lng, int radiusMeters, Integer categoryId, UUID viewerId) {
        int radius = Math.max(200, Math.min(radiusMeters, 50_000));
        String keyword = Categories.keyword(categoryId);
        String key = String.join("|", "n", keyword, round(lat), round(lng), String.valueOf(radius / 500));
        List<UUID> ids = searchCache.computeIfAbsent(key,
                () -> store(callProvider(() -> provider.nearby(lat, lng, radius, keyword))));
        // The keyword already narrows the kind of place; keep unknown-category results too.
        return summaries(ids, null, viewerId);
    }

    public List<PlaceSummary> popular(Integer categoryId, UUID viewerId) {
        List<PlaceRow> rows = places.popular(categoryId, 12);
        Map<UUID, UUID> saved = places.savedItemIds(viewerId, rows.stream().map(PlaceRow::id).toList());
        return rows.stream().map(r -> PlaceSummary.from(r, saved.get(r.id()))).toList();
    }

    public PlaceDetail detail(UUID id, UUID viewerId) {
        PlaceRow row = refreshIfStale(get(id));
        UUID savedItemId = places.savedItemIds(viewerId, List.of(id)).get(id);
        return PlaceDetail.from(row, places.stats(id), savedItemId, attributionFor(row.provider()));
    }

    public PlaceRow get(UUID id) {
        return places.find(id).orElseThrow(() -> new NotFoundException("Place not found."));
    }

    public Optional<URI> photo(UUID id) {
        PlaceRow row = get(id);
        if (row.photoRef() == null) {
            return Optional.empty();
        }
        if (row.photoRef().startsWith("https://")) {
            return OsmPlacesProvider.imageUri(row.photoRef(), 900);
        }
        if (!row.provider().equals(provider.id())) {
            return Optional.empty();
        }
        return photoCache.computeIfAbsent(id, () -> provider.photoUri(row.photoRef(), 900));
    }

    private PlaceRow refreshIfStale(PlaceRow row) {
        boolean stale = row.fetchedAt().isBefore(OffsetDateTime.now().minus(DETAILS_MAX_AGE));
        boolean needsDetails = row.summary() == null && row.website() == null;
        if (!row.provider().equals(provider.id()) || !(stale || needsDetails)) {
            return row;
        }
        try {
            Optional<PlaceCandidate> fresh = provider.details(row.externalId());
            if (fresh.isPresent()) {
                places.upsert(fresh.get());
                return places.find(row.id()).orElse(row);
            }
        } catch (RestClientException e) {
            log.warn("Could not refresh place {}: {}", row.id(), e.getMessage());
        }
        return row;
    }

    private List<UUID> store(List<PlaceCandidate> candidates) {
        List<UUID> ids = new ArrayList<>();
        for (PlaceCandidate candidate : candidates) {
            ids.add(places.upsert(candidate));
        }
        return ids.stream().distinct().toList();
    }

    private List<PlaceSummary> summaries(List<UUID> ids, Integer categoryId, UUID viewerId) {
        Map<UUID, PlaceRow> byId = new LinkedHashMap<>();
        places.findAll(ids).forEach(row -> byId.put(row.id(), row));
        Map<UUID, UUID> saved = places.savedItemIds(viewerId, ids);
        return ids.stream()
                .map(byId::get)
                .filter(row -> row != null && (categoryId == null || categoryId.equals(row.categoryId())))
                .map(row -> PlaceSummary.from(row, saved.get(row.id())))
                .toList();
    }

    private String attributionFor(String providerId) {
        return "GOOGLE".equals(providerId) ? "Google Maps" : "© OpenStreetMap contributors";
    }

    private static List<PlaceCandidate> callProvider(java.util.function.Supplier<List<PlaceCandidate>> call) {
        try {
            return call.get();
        } catch (RestClientException e) {
            log.warn("Places provider request failed: {}", e.getMessage());
            throw new ServiceUnavailableException("Place search is unavailable right now. Please try again shortly.");
        }
    }

    private static String round(Double value) {
        return value == null ? "-" : String.format(Locale.ROOT, "%.2f", value);
    }
}
