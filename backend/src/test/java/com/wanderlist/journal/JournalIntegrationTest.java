package com.wanderlist.journal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wanderlist.support.IntegrationTest;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class JournalIntegrationTest extends IntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0};

    @Test
    void visitingMarksTheItemVisitedAndPhotosStayPrivateUntilReviewed() throws Exception {
        var aiko = signUp("Aiko");
        var b = aiko.browser();
        String place = placeId(b, "Ichiran Shibuya");
        String item = json(b.postJson("/api/v1/bucket-list", "{\"placeId\":\"%s\"}".formatted(place)), "$.id");

        String visit = json(b.postJson("/api/v1/bucket-list/" + item + "/visits",
                        "{\"visitedOn\":\"2026-11-02\",\"rating\":5,\"notes\":\"Rich broth\"}")
                .andExpect(status().isCreated()), "$.id");
        b.get("/api/v1/bucket-list/" + item)
                .andExpect(jsonPath("$.status").value("VISITED"))
                .andExpect(jsonPath("$.visitCount").value(1));

        String photo = json(b.upload("/api/v1/visits/" + visit + "/photos",
                new MockMultipartFile("file", "bowl.png", "image/png", PNG)).andExpect(status().isCreated()), "$.id");
        b.get("/api/v1/photos/" + photo).andExpect(status().isOk());
        anonymous().get("/api/v1/photos/" + photo).andExpect(status().isNotFound());

        b.postJson("/api/v1/reviews", """
                {"placeId":"%s","visitId":"%s","rating":5,"body":"Worth the queue.","includePhotos":true}
                """.formatted(place, visit))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.photos", hasSize(1)))
                .andExpect(jsonPath("$.visitedOn").value("2026-11-02"));

        anonymous().get("/api/v1/photos/" + photo).andExpect(status().isOk());
        anonymous().get("/api/v1/places/" + place + "/reviews")
                .andExpect(jsonPath("$[0].author.handle").value(aiko.handle()))
                .andExpect(jsonPath("$[0].body").value("Worth the queue."));
        b.get("/api/v1/visits").andExpect(jsonPath("$[0].reviewId").exists());
        b.postJson("/api/v1/reviews", "{\"placeId\":\"%s\",\"rating\":4,\"body\":\"again\"}".formatted(place))
                .andExpect(status().isConflict());
    }

    @Test
    void visitsArePrivate() throws Exception {
        var b = signUp("Aiko").browser();
        String item = json(b.postJson("/api/v1/bucket-list", "{\"title\":\"Snow monkeys\"}"), "$.id");
        String visit = json(b.postJson("/api/v1/bucket-list/" + item + "/visits", "{\"visitedOn\":\"2026-01-10\"}"), "$.id");

        var ken = signUp("Ken").browser();
        ken.get("/api/v1/bucket-list/" + item + "/visits").andExpect(status().isNotFound());
        ken.putJson("/api/v1/visits/" + visit, "{\"visitedOn\":\"2026-01-11\"}").andExpect(status().isNotFound());
        ken.upload("/api/v1/visits/" + visit + "/photos", new MockMultipartFile("file", "x.png", "image/png", PNG))
                .andExpect(status().isNotFound());
        ken.get("/api/v1/visits").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void onlyRealImagesAreAccepted() throws Exception {
        var b = signUp("Aiko").browser();
        String item = json(b.postJson("/api/v1/bucket-list", "{\"title\":\"x\"}"), "$.id");
        String visit = json(b.postJson("/api/v1/bucket-list/" + item + "/visits", "{\"visitedOn\":\"2026-01-10\"}"), "$.id");

        b.upload("/api/v1/visits/" + visit + "/photos",
                        new MockMultipartFile("file", "evil.png", "image/png", "<script>alert(1)</script>".getBytes()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletingTheLastVisitPutsTheItemBack() throws Exception {
        var b = signUp("Aiko").browser();
        String item = json(b.postJson("/api/v1/bucket-list", "{\"title\":\"x\"}"), "$.id");
        String visit = json(b.postJson("/api/v1/bucket-list/" + item + "/visits", "{\"visitedOn\":\"2026-01-10\"}"), "$.id");

        b.delete("/api/v1/visits/" + visit).andExpect(status().isNoContent());
        b.get("/api/v1/bucket-list/" + item).andExpect(jsonPath("$.status").value("WANT"));
    }

    @Test
    void visitsCannotBeInTheFuture() throws Exception {
        var b = signUp("Aiko").browser();
        String item = json(b.postJson("/api/v1/bucket-list", "{\"title\":\"x\"}"), "$.id");
        b.postJson("/api/v1/bucket-list/" + item + "/visits",
                        "{\"visitedOn\":\"%s\"}".formatted(LocalDate.now().plusDays(3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.visitedOn").exists());
    }
}
