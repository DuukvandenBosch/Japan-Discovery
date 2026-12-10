package com.wanderlist.support;

import com.wanderlist.place.Categories;
import com.wanderlist.place.provider.PlaceCandidate;
import com.wanderlist.place.provider.PlacesProvider;
import java.net.URI;
import java.util.List;
import java.util.Optional;

/** A deterministic provider so tests never call Google or OpenStreetMap. */
public class FakePlacesProvider implements PlacesProvider {

    public static final List<PlaceCandidate> PLACES = List.of(
            candidate("fake-temple", "Sensō-ji", Categories.ATTRACTIONS, 35.7148, 139.7967, "https://example.org/temple.jpg"),
            candidate("fake-ramen", "Ichiran Shibuya", Categories.FOOD, 35.6614, 139.7010, null),
            candidate("fake-park", "Yoyogi Park", Categories.NATURE, 35.6717, 139.6949, null));

    private static PlaceCandidate candidate(String id, String name, int category, double lat, double lng, String photo) {
        return new PlaceCandidate("OSM", id, name, name + ", Tokyo, Japan", lat, lng, category, null, 4.5, 1200, 1,
                null, "https://www.openstreetmap.org/node/1", null, photo);
    }

    @Override
    public String id() {
        return "OSM";
    }

    @Override
    public String attribution() {
        return "test";
    }

    @Override
    public List<PlaceCandidate> search(String text, Double lat, Double lng) {
        return PLACES;
    }

    @Override
    public List<PlaceCandidate> nearby(double lat, double lng, int radiusMeters, String keyword) {
        return PLACES;
    }

    @Override
    public Optional<PlaceCandidate> details(String externalId) {
        return PLACES.stream().filter(p -> p.externalId().equals(externalId)).findFirst();
    }

    @Override
    public Optional<URI> photoUri(String photoRef, int maxWidthPx) {
        return Optional.empty();
    }
}
