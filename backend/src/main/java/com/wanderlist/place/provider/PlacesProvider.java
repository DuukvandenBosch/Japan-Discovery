package com.wanderlist.place.provider;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/** A source of real-world place data. Only the backend talks to providers. */
public interface PlacesProvider {

    /** Stored in place.provider, e.g. GOOGLE or OSM. */
    String id();

    /** Shown next to provider data, as the provider's terms require. */
    String attribution();

    /**
     * Free-text search, optionally biased towards a location.
     *
     * @param lat may be null
     * @param lng may be null
     */
    List<PlaceCandidate> search(String text, Double lat, Double lng);

    /** Places around a point; {@code keyword} narrows the kind of place (e.g. "restaurant"). */
    List<PlaceCandidate> nearby(double lat, double lng, int radiusMeters, String keyword);

    Optional<PlaceCandidate> details(String externalId);

    /** A short-lived, key-free URL for a photo reference, if there is one. */
    Optional<URI> photoUri(String photoRef, int maxWidthPx);
}
