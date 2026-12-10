package com.wanderlist.place.provider;

import com.wanderlist.place.Categories;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** Google Places API (New). The API key never leaves the backend. */
public class GooglePlacesProvider implements PlacesProvider {

    private static final Logger log = LoggerFactory.getLogger(GooglePlacesProvider.class);

    private static final String FIELDS = "id,displayName,formattedAddress,location,types,primaryType,rating,"
            + "userRatingCount,priceLevel,photos,websiteUri,googleMapsUri,editorialSummary";
    private static final String LIST_FIELDS = "places." + FIELDS.replace(",", ",places.");

    /** Photo names look like places/{placeId}/photos/{photoId}; anything else is refused. */
    private static final Pattern PHOTO_NAME = Pattern.compile("^places/[A-Za-z0-9_-]+/photos/[A-Za-z0-9_-]+$");

    private final RestClient http;
    private final String apiKey;

    public GooglePlacesProvider(RestClient.Builder builder, String apiKey) {
        this.http = builder.baseUrl("https://places.googleapis.com/v1").build();
        this.apiKey = apiKey;
    }

    @Override
    public String id() {
        return "GOOGLE";
    }

    @Override
    public String attribution() {
        return "Google Maps";
    }

    @Override
    public List<PlaceCandidate> search(String text, Double lat, Double lng) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("textQuery", text);
        body.put("pageSize", 20);
        if (lat != null && lng != null) {
            body.put("locationBias", circle(lat, lng, 50_000));
        }
        return searchText(body);
    }

    @Override
    public List<PlaceCandidate> nearby(double lat, double lng, int radiusMeters, String keyword) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("textQuery", keyword);
        body.put("pageSize", 20);
        body.put("locationBias", circle(lat, lng, radiusMeters));
        return searchText(body);
    }

    @Override
    public Optional<PlaceCandidate> details(String externalId) {
        try {
            JsonNode place = http.get()
                    .uri("/places/{id}", externalId)
                    .header("X-Goog-Api-Key", apiKey)
                    .header("X-Goog-FieldMask", FIELDS)
                    .retrieve()
                    .body(JsonNode.class);
            return Optional.ofNullable(place).map(GooglePlacesProvider::toCandidate);
        } catch (RestClientException e) {
            log.warn("Google place details failed for {}: {}", externalId, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<URI> photoUri(String photoRef, int maxWidthPx) {
        if (photoRef == null || !PHOTO_NAME.matcher(photoRef).matches()) {
            return Optional.empty();
        }
        try {
            // skipHttpRedirect returns the final googleusercontent URL, which carries no API key.
            JsonNode media = http.get()
                    .uri("/" + photoRef + "/media?maxWidthPx={w}&skipHttpRedirect=true", maxWidthPx)
                    .header("X-Goog-Api-Key", apiKey)
                    .retrieve()
                    .body(JsonNode.class);
            String uri = media == null ? null : text(media.path("photoUri"));
            return uri == null ? Optional.empty() : Optional.of(URI.create(uri));
        } catch (RestClientException | IllegalArgumentException e) {
            log.warn("Google photo lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private List<PlaceCandidate> searchText(Map<String, Object> body) {
        JsonNode response = http.post()
                .uri("/places:searchText")
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask", LIST_FIELDS)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        List<PlaceCandidate> results = new ArrayList<>();
        if (response != null) {
            for (JsonNode place : response.path("places").values()) {
                PlaceCandidate candidate = toCandidate(place);
                if (candidate != null) {
                    results.add(candidate);
                }
            }
        }
        return results;
    }

    private static Map<String, Object> circle(double lat, double lng, int radiusMeters) {
        return Map.of("circle", Map.of(
                "center", Map.of("latitude", lat, "longitude", lng),
                "radius", (double) Math.min(radiusMeters, 50_000)));
    }

    static PlaceCandidate toCandidate(JsonNode p) {
        String id = text(p.path("id"));
        JsonNode location = p.path("location");
        if (id == null || !location.path("latitude").isNumber()) {
            return null;
        }
        List<String> types = new ArrayList<>();
        String primaryType = text(p.path("primaryType"));
        if (primaryType != null) {
            types.add(primaryType);
        }
        p.path("types").values().forEach(t -> types.add(t.asString()));

        JsonNode photos = p.path("photos");
        String photoRef = photos.isArray() && !photos.isEmpty() ? text(photos.get(0).path("name")) : null;

        return new PlaceCandidate(
                "GOOGLE",
                id,
                textOr(p.path("displayName").path("text"), "Unnamed place"),
                text(p.path("formattedAddress")),
                location.path("latitude").asDouble(),
                location.path("longitude").asDouble(),
                Categories.fromTypes(types),
                primaryType,
                p.path("rating").isNumber() ? p.path("rating").asDouble() : null,
                p.path("userRatingCount").isNumber() ? p.path("userRatingCount").asInt() : null,
                priceLevel(text(p.path("priceLevel"))),
                text(p.path("websiteUri")),
                text(p.path("googleMapsUri")),
                text(p.path("editorialSummary").path("text")),
                photoRef);
    }

    private static Integer priceLevel(String level) {
        if (level == null) {
            return null;
        }
        return switch (level) {
            case "PRICE_LEVEL_FREE" -> 0;
            case "PRICE_LEVEL_INEXPENSIVE" -> 1;
            case "PRICE_LEVEL_MODERATE" -> 2;
            case "PRICE_LEVEL_EXPENSIVE" -> 3;
            case "PRICE_LEVEL_VERY_EXPENSIVE" -> 4;
            default -> null;
        };
    }

    private static String text(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asString();
    }

    private static String textOr(JsonNode node, String fallback) {
        String value = text(node);
        return value == null || value.isBlank() ? fallback : value;
    }
}
