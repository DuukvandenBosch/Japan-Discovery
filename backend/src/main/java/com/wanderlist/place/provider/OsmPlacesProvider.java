package com.wanderlist.place.provider;

import com.wanderlist.place.Categories;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/**
 * OpenStreetMap data via Nominatim, used when no Google key is configured.
 * Follows the Nominatim usage policy: identifying User-Agent and at most one request per second.
 */
public class OsmPlacesProvider implements PlacesProvider {

    private static final Logger log = LoggerFactory.getLogger(OsmPlacesProvider.class);
    private static final Pattern EXTERNAL_ID = Pattern.compile("^[NWR][0-9]{1,15}$");
    private static final long MIN_INTERVAL_MS = 1100;

    private final RestClient http;
    private final String baseUrl;
    private long lastRequestAt;

    public OsmPlacesProvider(RestClient.Builder builder, String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = builder
                .defaultHeader("User-Agent", "Wanderlist/0.1 (self-hosted travel bucket list)")
                .defaultHeader("Accept-Language", "en")
                .build();
    }

    @Override
    public String id() {
        return "OSM";
    }

    @Override
    public String attribution() {
        return "© OpenStreetMap contributors";
    }

    @Override
    public List<PlaceCandidate> search(String text, Double lat, Double lng) {
        String viewbox = lat != null && lng != null ? viewbox(lat, lng, 0.5) : null;
        return query(text, viewbox, false);
    }

    @Override
    public List<PlaceCandidate> nearby(double lat, double lng, int radiusMeters, String keyword) {
        double delta = Math.max(0.01, radiusMeters / 111_000.0);
        return query(keyword, viewbox(lat, lng, delta), true);
    }

    @Override
    public Optional<PlaceCandidate> details(String externalId) {
        if (!EXTERNAL_ID.matcher(externalId).matches()) {
            return Optional.empty();
        }
        List<PlaceCandidate> found = fetch("/lookup?osm_ids=" + externalId + "&format=jsonv2&extratags=1&addressdetails=0");
        return found.stream().findFirst();
    }

    @Override
    public Optional<URI> photoUri(String photoRef, int maxWidthPx) {
        return imageUri(photoRef, maxWidthPx);
    }

    /**
     * A browser-loadable image URL for a stored https photo reference. OSM image tags often link to
     * the Wikimedia Commons file *page*; those are rewritten to the image itself.
     */
    public static Optional<URI> imageUri(String photoRef, int maxWidthPx) {
        if (photoRef == null || !photoRef.startsWith("https://")) {
            return Optional.empty();
        }
        String target = photoRef;
        if (photoRef.startsWith(COMMONS_FILE_PAGE)) {
            String file = photoRef.substring(COMMONS_FILE_PAGE.length()).split("[?#]")[0].replace(' ', '_');
            target = "https://commons.wikimedia.org/wiki/Special:FilePath/" + file + "?width=" + maxWidthPx;
        }
        try {
            return Optional.of(URI.create(target));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static final String COMMONS_FILE_PAGE = "https://commons.wikimedia.org/wiki/File:";

    private List<PlaceCandidate> query(String text, String viewbox, boolean bounded) {
        StringBuilder path = new StringBuilder("/search?format=jsonv2&limit=20&extratags=1&addressdetails=0&q=")
                .append(URLEncoder.encode(text, StandardCharsets.UTF_8));
        if (viewbox != null) {
            path.append("&viewbox=").append(viewbox);
            if (bounded) {
                path.append("&bounded=1");
            }
        }
        return fetch(path.toString());
    }

    private List<PlaceCandidate> fetch(String pathAndQuery) {
        throttle();
        try {
            JsonNode response = http.get().uri(URI.create(baseUrl + pathAndQuery)).retrieve().body(JsonNode.class);
            List<PlaceCandidate> results = new ArrayList<>();
            if (response != null) {
                for (JsonNode item : response.values()) {
                    PlaceCandidate candidate = toCandidate(item);
                    if (candidate != null) {
                        results.add(candidate);
                    }
                }
            }
            return results;
        } catch (RestClientException e) {
            log.warn("Nominatim request failed: {}", e.getMessage());
            throw e;
        }
    }

    private synchronized void throttle() {
        long wait = lastRequestAt + MIN_INTERVAL_MS - System.currentTimeMillis();
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastRequestAt = System.currentTimeMillis();
    }

    private static String viewbox(double lat, double lng, double delta) {
        return String.format(Locale.ROOT, "%.5f,%.5f,%.5f,%.5f", lng - delta, lat + delta, lng + delta, lat - delta);
    }

    static PlaceCandidate toCandidate(JsonNode item) {
        String osmType = text(item.path("osm_type"));
        String osmId = text(item.path("osm_id"));
        String lat = text(item.path("lat"));
        String lon = text(item.path("lon"));
        if (osmType == null || osmId == null || lat == null || lon == null || osmType.isEmpty()) {
            return null;
        }
        String externalId = osmType.substring(0, 1).toUpperCase(Locale.ROOT) + osmId;
        String displayName = text(item.path("display_name"));
        String name = text(item.path("name"));
        if (name == null || name.isBlank()) {
            name = displayName == null ? "Unnamed place" : displayName.split(",")[0];
        }
        String clazz = text(item.path("category"));
        String type = text(item.path("type"));
        JsonNode extra = item.path("extratags");

        Integer category = Categories.fromType(type);
        if (category == null && "natural".equals(clazz)) {
            category = Categories.NATURE;
        } else if (category == null && ("historic".equals(clazz) || "tourism".equals(clazz))) {
            category = Categories.ATTRACTIONS;
        } else if (category == null && "shop".equals(clazz)) {
            category = Categories.SHOPPING;
        }

        try {
            return new PlaceCandidate(
                    "OSM",
                    externalId,
                    name,
                    displayName,
                    Double.parseDouble(lat),
                    Double.parseDouble(lon),
                    category,
                    type,
                    null,
                    null,
                    null,
                    httpsOrNull(text(extra.path("website"))),
                    "https://www.openstreetmap.org/" + osmType.toLowerCase(Locale.ROOT) + "/" + osmId,
                    null,
                    photo(extra));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** An OSM image tag or a Wikimedia Commons file, as an https URL. */
    private static String photo(JsonNode extra) {
        String image = httpsOrNull(text(extra.path("image")));
        if (image != null) {
            return image;
        }
        String commons = text(extra.path("wikimedia_commons"));
        if (commons != null && commons.startsWith("File:")) {
            String file = commons.substring("File:".length()).replace(' ', '_');
            return "https://commons.wikimedia.org/wiki/Special:FilePath/"
                    + URLEncoder.encode(file, StandardCharsets.UTF_8).replace("+", "%20") + "?width=800";
        }
        return null;
    }

    private static String httpsOrNull(String url) {
        return url != null && url.startsWith("https://") && url.length() <= 1000 ? url : null;
    }

    private static String text(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asString();
    }
}
