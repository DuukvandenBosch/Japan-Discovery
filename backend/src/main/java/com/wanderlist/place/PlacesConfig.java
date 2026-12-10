package com.wanderlist.place;

import com.wanderlist.place.provider.GooglePlacesProvider;
import com.wanderlist.place.provider.OsmPlacesProvider;
import com.wanderlist.place.provider.PlacesProvider;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Chooses the places provider: Google when a server key is configured, OpenStreetMap otherwise. */
@Configuration
public class PlacesConfig {

    private static final Logger log = LoggerFactory.getLogger(PlacesConfig.class);

    @Bean
    PlacesProvider placesProvider(@Value("${wanderlist.places.google-api-key:}") String googleKey,
                                  @Value("${wanderlist.places.nominatim-url:https://nominatim.openstreetmap.org}") String nominatimUrl) {
        java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(java.net.http.HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(10));
        RestClient.Builder configured = RestClient.builder().requestFactory(factory);

        if (googleKey != null && !googleKey.isBlank()) {
            log.info("Places provider: Google Places API (New)");
            return new GooglePlacesProvider(configured, googleKey.trim());
        }
        log.info("Places provider: OpenStreetMap Nominatim (set GOOGLE_MAPS_SERVER_API_KEY to use Google)");
        return new OsmPlacesProvider(configured, nominatimUrl);
    }
}
