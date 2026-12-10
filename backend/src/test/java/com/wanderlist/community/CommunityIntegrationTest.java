package com.wanderlist.community;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wanderlist.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class CommunityIntegrationTest extends IntegrationTest {

    @Test
    void publicProfilesShowOnlyPublicThings() throws Exception {
        var aiko = signUp("Aiko");
        var b = aiko.browser();
        b.postJson("/api/v1/collections", "{\"name\":\"Hidden\"}");
        b.postJson("/api/v1/collections", "{\"name\":\"Shared\",\"visibility\":\"PUBLIC\"}");
        b.postJson("/api/v1/bucket-list", "{\"title\":\"Private dream\"}");

        anonymous().get("/api/v1/users/" + aiko.handle())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Aiko"))
                .andExpect(jsonPath("$.mine").value(false))
                .andExpect(jsonPath("$.stats.saved").value(1))
                .andExpect(jsonPath("$.collections[*].name", hasItem("Shared")))
                .andExpect(jsonPath("$.collections[*].name", not(hasItem("Hidden"))))
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void privateProfilesAreHiddenFromOthers() throws Exception {
        var aiko = signUp("Aiko");
        aiko.browser().patchJson("/api/v1/me/profile", "{\"profilePublic\":false,\"bio\":\"Slow traveller\"}")
                .andExpect(jsonPath("$.user.profilePublic").value(false))
                .andExpect(jsonPath("$.user.bio").value("Slow traveller"));

        anonymous().get("/api/v1/users/" + aiko.handle()).andExpect(status().isNotFound());
        signUp("Ken").browser().get("/api/v1/users/" + aiko.handle()).andExpect(status().isNotFound());
        aiko.browser().get("/api/v1/users/" + aiko.handle()).andExpect(status().isOk()).andExpect(jsonPath("$.mine").value(true));
    }

    @Test
    void suggestionsAreListedSeparately() throws Exception {
        var b = signUp("Aiko").browser();
        b.postJson("/api/v1/suggestions", "{\"name\":\"Hidden waterfall\",\"categoryId\":5,\"lat\":35.1,\"lng\":139.1}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"));
        b.postJson("/api/v1/suggestions", "{\"name\":\"Half a location\",\"categoryId\":5,\"lat\":35.1}")
                .andExpect(status().isBadRequest());
        anonymous().get("/api/v1/community/suggestions").andExpect(jsonPath("$[*].name", hasItem("Hidden waterfall")));
        anonymous().postJson("/api/v1/suggestions", "{\"name\":\"x\",\"categoryId\":1}").andExpect(status().isUnauthorized());
    }

    @Test
    void popularPlacesComeFromCommunityActivity() throws Exception {
        var b = signUp("Aiko").browser();
        String park = placeId(b, "Yoyogi Park");
        b.postJson("/api/v1/bucket-list", "{\"placeId\":\"%s\"}".formatted(park));
        anonymous().get("/api/v1/places/popular").andExpect(jsonPath("$[*].id", hasItem(park)));
    }
}
