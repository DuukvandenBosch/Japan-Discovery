package com.wanderlist.place.provider;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class OsmPlacesProviderTest {

    private final OsmPlacesProvider provider = new OsmPlacesProvider(RestClient.builder(), "https://nominatim.invalid");

    @Test
    void commonsFilePagesBecomeImageUrls() {
        assertThat(provider.photoUri("https://commons.wikimedia.org/wiki/File:Sensoji 2023.jpg", 800))
                .contains(URI.create("https://commons.wikimedia.org/wiki/Special:FilePath/Sensoji_2023.jpg?width=800"));
    }

    @Test
    void directImageLinksPassThroughAndUnsafeOnesAreDropped() {
        assertThat(provider.photoUri("https://example.org/a.jpg", 800)).contains(URI.create("https://example.org/a.jpg"));
        assertThat(provider.photoUri("http://example.org/a.jpg", 800)).isEqualTo(Optional.empty());
        assertThat(provider.photoUri("https://example.org/has space.jpg", 800)).isEqualTo(Optional.empty());
        assertThat(provider.photoUri(null, 800)).isEmpty();
    }
}
