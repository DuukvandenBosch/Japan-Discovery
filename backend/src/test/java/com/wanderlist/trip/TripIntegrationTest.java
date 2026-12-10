package com.wanderlist.trip;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wanderlist.support.BrowserSession;
import com.wanderlist.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class TripIntegrationTest extends IntegrationTest {

    private static final String TRIP = """
            {"name":"Japan spring","destination":"Japan","startDate":"2027-04-01","endDate":"2027-04-05",
             "budget":2000,"currency":"EUR"}
            """;

    private String createTrip(BrowserSession b) throws Exception {
        return json(b.postJson("/api/v1/trips", TRIP)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dayCount").value(5))
                .andExpect(jsonPath("$.role").value("OWNER")), "$.id");
    }

    @Test
    void tripsAreOnlyVisibleToMembers() throws Exception {
        var aiko = signUp("Aiko");
        var ken = signUp("Ken");
        String trip = createTrip(aiko.browser());

        ken.browser().get("/api/v1/trips/" + trip).andExpect(status().isNotFound());
        ken.browser().postJson("/api/v1/trips/" + trip + "/items", "{\"title\":\"x\"}").andExpect(status().isNotFound());

        aiko.browser().postJson("/api/v1/trips/" + trip + "/members", "{\"handle\":\"%s\"}".formatted(ken.handle()))
                .andExpect(jsonPath("$.members", hasSize(2)));
        ken.browser().get("/api/v1/trips/" + trip).andExpect(status().isOk()).andExpect(jsonPath("$.trip.role").value("EDITOR"));
        ken.browser().get("/api/v1/trips").andExpect(jsonPath("$[*].id", contains(trip)));

        // Editors plan together, but only the owner deletes the trip or removes others.
        ken.browser().postJson("/api/v1/trips/" + trip + "/items", "{\"title\":\"Sushi breakfast\",\"dayNumber\":2}")
                .andExpect(jsonPath("$.itinerary[0].addedBy").value(ken.handle()));
        ken.browser().delete("/api/v1/trips/" + trip).andExpect(status().isForbidden());
        ken.browser().delete("/api/v1/trips/" + trip + "/members/" + aiko.handle()).andExpect(status().isBadRequest());

        // An editor can leave.
        ken.browser().delete("/api/v1/trips/" + trip + "/members/" + ken.handle()).andExpect(status().isNoContent());
        ken.browser().get("/api/v1/trips/" + trip).andExpect(status().isNotFound());
    }

    @Test
    void addingFromTheBucketListMarksItPlanned() throws Exception {
        var b = signUp("Aiko").browser();
        String trip = createTrip(b);
        String item = json(b.postJson("/api/v1/bucket-list", "{\"placeId\":\"%s\"}".formatted(placeId(b, "Sensō-ji"))), "$.id");

        b.postJson("/api/v1/trips/" + trip + "/items", "{\"bucketListItemId\":\"%s\",\"dayNumber\":1,\"startTime\":\"09:00\"}".formatted(item))
                .andExpect(jsonPath("$.itinerary[0].title").value("Sensō-ji"))
                .andExpect(jsonPath("$.itinerary[0].place.name").value("Sensō-ji"))
                .andExpect(jsonPath("$.itinerary[0].startTime").value("09:00:00"))
                .andExpect(jsonPath("$.itinerary[0].bucketListItemId").value(item));
        b.get("/api/v1/bucket-list/" + item).andExpect(jsonPath("$.status").value("PLANNED"));

        b.postJson("/api/v1/trips/" + trip + "/items", "{\"title\":\"Too late\",\"dayNumber\":9}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void arrangeMovesItemsBetweenDaysAndShorterTripsUnschedule() throws Exception {
        var b = signUp("Aiko").browser();
        String trip = createTrip(b);
        b.postJson("/api/v1/trips/" + trip + "/items", "{\"title\":\"A\",\"dayNumber\":1}");
        var detail = b.postJson("/api/v1/trips/" + trip + "/items", "{\"title\":\"B\"}");
        String a = json(detail, "$.itinerary[?(@.title == 'A')].id").toString().replaceAll("[\\[\\]\"]", "");
        String bId = json(detail, "$.itinerary[?(@.title == 'B')].id").toString().replaceAll("[\\[\\]\"]", "");

        b.putJson("/api/v1/trips/" + trip + "/items/arrangement", """
                {"placements":[{"id":"%s","dayNumber":5,"position":1},{"id":"%s","dayNumber":5,"position":0}]}
                """.formatted(a, bId))
                .andExpect(jsonPath("$.itinerary[*].title", contains("B", "A")))
                .andExpect(jsonPath("$.itinerary[0].dayNumber").value(5));

        b.patchJson("/api/v1/trips/" + trip, "{\"endDate\":\"2027-04-03\"}")
                .andExpect(jsonPath("$.trip.dayCount").value(3))
                .andExpect(jsonPath("$.itinerary[0].dayNumber").doesNotExist());
        b.patchJson("/api/v1/trips/" + trip, "{\"endDate\":\"2027-03-01\"}").andExpect(status().isBadRequest());
    }

    @Test
    void budgetTotalsAreCalculatedByTheServer() throws Exception {
        var b = signUp("Aiko").browser();
        String trip = createTrip(b);
        b.postJson("/api/v1/trips/" + trip + "/expenses",
                "{\"description\":\"Ryokan\",\"category\":\"ACCOMMODATION\",\"estimatedAmount\":600,\"actualAmount\":650.50}");
        b.postJson("/api/v1/trips/" + trip + "/expenses",
                "{\"description\":\"JR Pass\",\"category\":\"TRANSPORT\",\"estimatedAmount\":300}")
                .andExpect(jsonPath("$.budget.budget").value(2000))
                .andExpect(jsonPath("$.budget.estimatedTotal").value(900))
                .andExpect(jsonPath("$.budget.actualTotal").value(650.5))
                .andExpect(jsonPath("$.budget.remaining").value(1349.5))
                .andExpect(jsonPath("$.budget.byCategory", hasSize(2)));

        b.postJson("/api/v1/trips/" + trip + "/expenses", "{\"description\":\"x\",\"category\":\"FOOD\",\"actualAmount\":-1}")
                .andExpect(status().isBadRequest());
    }
}
