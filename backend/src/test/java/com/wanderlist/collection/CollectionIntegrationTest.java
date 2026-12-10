package com.wanderlist.collection;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wanderlist.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class CollectionIntegrationTest extends IntegrationTest {

    @Test
    void privateCollectionsExistOnlyForTheirOwner() throws Exception {
        var aiko = signUp("Aiko");
        String id = json(aiko.browser().postJson("/api/v1/collections", "{\"name\":\"Tokyo weekend\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.visibility").value("PRIVATE")), "$.id");

        aiko.browser().get("/api/v1/collections/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.mine").value(true));
        signUp("Ken").browser().get("/api/v1/collections/" + id).andExpect(status().isNotFound());
        anonymous().get("/api/v1/collections/" + id).andExpect(status().isNotFound());
    }

    @Test
    void sharedCollectionsHideTheOwnersPrivateNotes() throws Exception {
        var aiko = signUp("Aiko");
        var b = aiko.browser();
        String item = json(b.postJson("/api/v1/bucket-list",
                "{\"placeId\":\"%s\",\"notes\":\"my secret note\"}".formatted(placeId(b, "Yoyogi Park"))), "$.id");
        String id = json(b.postJson("/api/v1/collections", "{\"name\":\"Green Tokyo\",\"visibility\":\"LINK\"}"), "$.id");
        b.postJson("/api/v1/collections/" + id + "/items", "{\"itemId\":\"%s\"}".formatted(item)).andExpect(status().isNoContent());

        b.get("/api/v1/collections/" + id).andExpect(jsonPath("$.entries[0].notes").value("my secret note"));
        anonymous().get("/api/v1/collections/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mine").value(false))
                .andExpect(jsonPath("$.entries[0].title").value("Yoyogi Park"))
                .andExpect(jsonPath("$.entries[0].notes").doesNotExist())
                .andExpect(jsonPath("$.entries[0].status").doesNotExist());

        // LINK collections are not listed publicly; PUBLIC ones are.
        anonymous().get("/api/v1/community/collections").andExpect(jsonPath("$[*].id", not(hasItem(id))));
        b.patchJson("/api/v1/collections/" + id, "{\"visibility\":\"PUBLIC\"}").andExpect(status().isOk());
        anonymous().get("/api/v1/community/collections").andExpect(jsonPath("$[*].id", hasItem(id)));
    }

    @Test
    void onlyYourOwnItemsCanBeAdded() throws Exception {
        var aiko = signUp("Aiko");
        var ken = signUp("Ken");
        String kensItem = json(ken.browser().postJson("/api/v1/bucket-list", "{\"title\":\"Ken's plan\"}"), "$.id");
        String id = json(aiko.browser().postJson("/api/v1/collections", "{\"name\":\"Mine\"}"), "$.id");

        aiko.browser().postJson("/api/v1/collections/" + id + "/items", "{\"itemId\":\"%s\"}".formatted(kensItem))
                .andExpect(status().isNotFound());
        ken.browser().patchJson("/api/v1/collections/" + id, "{\"name\":\"stolen\"}").andExpect(status().isNotFound());
        ken.browser().delete("/api/v1/collections/" + id).andExpect(status().isNotFound());
    }

    @Test
    void reorderAndRemove() throws Exception {
        var b = signUp("Aiko").browser();
        String one = json(b.postJson("/api/v1/bucket-list", "{\"title\":\"One\"}"), "$.id");
        String two = json(b.postJson("/api/v1/bucket-list", "{\"title\":\"Two\"}"), "$.id");
        String id = json(b.postJson("/api/v1/collections", "{\"name\":\"Order\"}"), "$.id");
        b.postJson("/api/v1/collections/" + id + "/items", "{\"itemId\":\"%s\"}".formatted(one));
        b.postJson("/api/v1/collections/" + id + "/items", "{\"itemId\":\"%s\"}".formatted(two));
        b.get("/api/v1/collections/" + id).andExpect(jsonPath("$.entries[*].title", contains("One", "Two")));

        b.putJson("/api/v1/collections/" + id + "/items/order", "{\"itemIds\":[\"%s\",\"%s\"]}".formatted(two, one))
                .andExpect(status().isNoContent());
        b.get("/api/v1/collections/" + id).andExpect(jsonPath("$.entries[*].title", contains("Two", "One")));
        b.putJson("/api/v1/collections/" + id + "/items/order", "{\"itemIds\":[\"%s\"]}".formatted(two))
                .andExpect(status().isBadRequest());

        b.delete("/api/v1/collections/" + id + "/items/" + two).andExpect(status().isNoContent());
        b.get("/api/v1/collections/" + id).andExpect(jsonPath("$.entries", hasSize(1)));
        b.get("/api/v1/bucket-list/" + one).andExpect(jsonPath("$.collectionIds[0]").value(id));
    }

    @Test
    void coverLinksMustBeHttps() throws Exception {
        signUp("Aiko").browser()
                .postJson("/api/v1/collections", "{\"name\":\"x\",\"coverUrl\":\"javascript:alert(1)\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.coverUrl").exists());
    }
}
