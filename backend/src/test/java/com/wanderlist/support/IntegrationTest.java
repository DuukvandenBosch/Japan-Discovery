package com.wanderlist.support;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Base for API tests: a real database, a fake places provider, and helpers for signed-in users. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    @Autowired
    protected MockMvc mvc;

    /** A new browser that is not signed in (but has its CSRF cookie). */
    protected BrowserSession anonymous() throws Exception {
        BrowserSession browser = new BrowserSession(mvc);
        browser.get("/api/v1/auth/session").andExpect(status().isOk());
        return browser;
    }

    /** Registers a fresh user and returns their signed-in browser. */
    protected Traveller signUp(String name) throws Exception {
        BrowserSession browser = anonymous();
        String handle = (name + "_" + UUID.randomUUID().toString().substring(0, 6)).toLowerCase();
        browser.postJson("/api/v1/auth/register", """
                {"email":"%s@example.com","handle":"%s","displayName":"%s","password":"correct horse battery"}
                """.formatted(handle, handle, name)).andExpect(status().isCreated());
        return new Traveller(handle, browser);
    }

    public record Traveller(String handle, BrowserSession browser) {}

    /** Reads a value from a JSON response. */
    protected static <T> T json(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }

    /** Searches (fake provider) and returns the id of the place with this name. */
    protected String placeId(BrowserSession browser, String name) throws Exception {
        ResultActions result = browser.get("/api/v1/places/search?q=tokyo").andExpect(status().isOk());
        return json(result, "$[?(@.name == '" + name + "')].id").toString().replaceAll("[\\[\\]\"]", "");
    }
}
