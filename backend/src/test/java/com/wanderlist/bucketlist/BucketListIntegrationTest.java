package com.wanderlist.bucketlist;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wanderlist.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class BucketListIntegrationTest extends IntegrationTest {

    @Test
    void searchIsPublicAndStoresEachPlaceOnce() throws Exception {
        var visitor = anonymous();
        String first = placeId(visitor, "Sensō-ji");
        String again = placeId(visitor, "Sensō-ji");
        org.assertj.core.api.Assertions.assertThat(first).isEqualTo(again).isNotBlank();

        visitor.get("/api/v1/places/" + first)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.place.name").value("Sensō-ji"))
                .andExpect(jsonPath("$.place.photoUrl").value("/api/v1/places/" + first + "/photo"))
                .andExpect(jsonPath("$.place.savedItemId").doesNotExist());
    }

    @Test
    void saveAPlaceAndSeeItMarkedAsSaved() throws Exception {
        var aiko = signUp("Aiko");
        String temple = placeId(aiko.browser(), "Sensō-ji");

        var created = aiko.browser().postJson("/api/v1/bucket-list", """
                {"placeId":"%s","notes":"Go at dawn","priority":1,"tags":["Tokyo","temples"," tokyo "]}
                """.formatted(temple))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Sensō-ji"))
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.status").value("WANT"))
                .andExpect(jsonPath("$.tags", contains("temples", "Tokyo")));
        String itemId = json(created, "$.id");

        aiko.browser().get("/api/v1/places/" + temple).andExpect(jsonPath("$.place.savedItemId").value(itemId));
        aiko.browser().postJson("/api/v1/bucket-list", "{\"placeId\":\"%s\"}".formatted(temple))
                .andExpect(status().isConflict());
    }

    @Test
    void manualItemsNeedATitle() throws Exception {
        var aiko = signUp("Aiko");
        aiko.browser().postJson("/api/v1/bucket-list", "{\"notes\":\"no title\"}").andExpect(status().isBadRequest());
        aiko.browser().postJson("/api/v1/bucket-list", "{\"title\":\"Ride the Shinkansen\",\"categoryId\":2}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.place").doesNotExist());
    }

    @Test
    void filtersAndSearch() throws Exception {
        var aiko = signUp("Aiko");
        var b = aiko.browser();
        b.postJson("/api/v1/bucket-list", "{\"placeId\":\"%s\",\"tags\":[\"food\"]}".formatted(placeId(b, "Ichiran Shibuya")));
        b.postJson("/api/v1/bucket-list", "{\"placeId\":\"%s\",\"status\":\"VISITED\"}".formatted(placeId(b, "Yoyogi Park")));
        b.postJson("/api/v1/bucket-list", "{\"title\":\"See snow monkeys\"}");

        b.get("/api/v1/bucket-list").andExpect(jsonPath("$", hasSize(3)));
        b.get("/api/v1/bucket-list?status=VISITED").andExpect(jsonPath("$[*].title", contains("Yoyogi Park")));
        b.get("/api/v1/bucket-list?tag=FOOD").andExpect(jsonPath("$[*].title", contains("Ichiran Shibuya")));
        b.get("/api/v1/bucket-list?q=monkey").andExpect(jsonPath("$[*].title", contains("See snow monkeys")));
        b.get("/api/v1/bucket-list?category=5").andExpect(jsonPath("$[*].title", contains("Yoyogi Park")));
        b.get("/api/v1/bucket-list/stats")
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.visited").value(1));
        b.get("/api/v1/bucket-list/tags").andExpect(jsonPath("$[0].name").value("food"));
    }

    @Test
    void itemsArePrivateToTheirOwner() throws Exception {
        var aiko = signUp("Aiko");
        var ken = signUp("Ken");
        String itemId = json(aiko.browser().postJson("/api/v1/bucket-list", "{\"title\":\"Secret onsen\"}"), "$.id");

        ken.browser().get("/api/v1/bucket-list/" + itemId).andExpect(status().isNotFound());
        ken.browser().patchJson("/api/v1/bucket-list/" + itemId, "{\"title\":\"mine now\"}").andExpect(status().isNotFound());
        ken.browser().delete("/api/v1/bucket-list/" + itemId).andExpect(status().isNotFound());
        ken.browser().get("/api/v1/bucket-list").andExpect(jsonPath("$", hasSize(0)));
        anonymous().get("/api/v1/bucket-list").andExpect(status().isUnauthorized());

        aiko.browser().get("/api/v1/bucket-list/" + itemId).andExpect(jsonPath("$.title").value("Secret onsen"));
    }

    @Test
    void updateAndDelete() throws Exception {
        var aiko = signUp("Aiko");
        String itemId = json(aiko.browser().postJson("/api/v1/bucket-list", "{\"title\":\"Hike Fuji\",\"tags\":[\"a\"]}"), "$.id");

        aiko.browser().patchJson("/api/v1/bucket-list/" + itemId, "{\"status\":\"PLANNED\",\"priority\":3,\"tags\":[]}")
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.priority").value(3))
                .andExpect(jsonPath("$.title").value("Hike Fuji"))
                .andExpect(jsonPath("$.tags", hasSize(0)));
        aiko.browser().patchJson("/api/v1/bucket-list/" + itemId, "{\"status\":\"DONE\"}").andExpect(status().isBadRequest());

        aiko.browser().delete("/api/v1/bucket-list/" + itemId).andExpect(status().isNoContent());
        aiko.browser().get("/api/v1/bucket-list/" + itemId).andExpect(status().isNotFound());
    }
}
