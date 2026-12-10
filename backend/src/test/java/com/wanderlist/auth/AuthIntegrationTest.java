package com.wanderlist.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wanderlist.config.SecurityConfig;
import com.wanderlist.support.BrowserSession;
import com.wanderlist.support.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    BrowserSession browser;
    String handle;
    String email;

    @BeforeEach
    void setUp() throws Exception {
        browser = new BrowserSession(mvc);
        // Unique per test: all tests share one database.
        handle = "user_" + UUID.randomUUID().toString().substring(0, 8);
        email = handle + "@Example.com";
        // Like the SPA on startup: ask for the session, which also issues the CSRF cookie.
        browser.get("/api/v1/auth/session").andExpect(status().isOk());
    }

    @Test
    void anonymousSessionIssuesCsrfCookieButNoSession() throws Exception {
        BrowserSession fresh = new BrowserSession(mvc);
        fresh.get("/api/v1/auth/session")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.user").doesNotExist());

        assertThat(fresh.cookie("XSRF-TOKEN")).isNotBlank();
        assertThat(fresh.cookie(SecurityConfig.SESSION_COOKIE)).isNull();
    }

    @Test
    void registerSignsInAndNormalizesEmailAndHandle() throws Exception {
        MvcResult result = browser.postJson("/api/v1/auth/register", registerJson(email, handle.toUpperCase(), "Aiko"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.user.email").value(email.toLowerCase()))
                .andExpect(jsonPath("$.user.handle").value(handle))
                .andExpect(jsonPath("$.user.displayName").value("Aiko"))
                .andExpect(content().string(not(containsString("password"))))
                .andReturn();

        assertThat(browser.cookie(SecurityConfig.SESSION_COOKIE)).isNotBlank();
        assertThat(result.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                .filteredOn(header -> header.startsWith(SecurityConfig.SESSION_COOKIE + "="))
                .singleElement()
                .satisfies(header -> assertThat(header).contains("HttpOnly").contains("SameSite=Lax").contains("Path=/"));

        // Sessions are stored in PostgreSQL and last 30 days of inactivity.
        Integer maxInactive = jdbc.queryForObject(
                "select max_inactive_interval from spring_session order by creation_time desc limit 1", Integer.class);
        assertThat(maxInactive).isEqualTo(30 * 24 * 60 * 60);

        browser.get("/api/v1/auth/session")
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.user.handle").value(handle));
    }

    @Test
    void duplicateEmailOrHandleIsRejectedRegardlessOfCase() throws Exception {
        browser.postJson("/api/v1/auth/register", registerJson(email, handle, "Aiko")).andExpect(status().isCreated());

        BrowserSession other = new BrowserSession(mvc);
        other.get("/api/v1/auth/session");
        other.postJson("/api/v1/auth/register", registerJson(email.toUpperCase(), "other_" + handle, "Ken"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An account with this email already exists."));
        other.postJson("/api/v1/auth/register", registerJson("other." + email, handle.toUpperCase(), "Ken"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This handle is already taken."));
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        browser.postJson("/api/v1/auth/register", registerJson("not-an-email", "a!", "", "short"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.handle").exists())
                .andExpect(jsonPath("$.errors.displayName").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void loginAndLogout() throws Exception {
        browser.postJson("/api/v1/auth/register", registerJson(email, handle, "Aiko")).andExpect(status().isCreated());
        browser.post("/api/v1/auth/logout").andExpect(status().isNoContent());
        browser.get("/api/v1/auth/session").andExpect(jsonPath("$.authenticated").value(false));

        browser.postJson("/api/v1/auth/login", loginJson(email.toUpperCase(), "correct horse battery"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.handle").value(handle));
        browser.get("/api/v1/auth/session").andExpect(jsonPath("$.authenticated").value(true));

        browser.post("/api/v1/auth/logout").andExpect(status().isNoContent());
        browser.get("/api/v1/auth/session").andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameAnswer() throws Exception {
        browser.postJson("/api/v1/auth/register", registerJson(email, handle, "Aiko")).andExpect(status().isCreated());
        browser.post("/api/v1/auth/logout");
        browser.get("/api/v1/auth/session"); // logout clears the CSRF token; the SPA fetches a new one

        browser.postJson("/api/v1/auth/login", loginJson(email, "wrong password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password."));
        browser.postJson("/api/v1/auth/login", loginJson("nobody-" + email, "wrong password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password."));
    }

    @Test
    void stateChangingRequestsRequireCsrfToken() throws Exception {
        browser.postJsonWithoutCsrf("/api/v1/auth/register", registerJson(email, handle, "Aiko"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginRotatesTheCsrfToken() throws Exception {
        String before = browser.cookie("XSRF-TOKEN");
        browser.postJson("/api/v1/auth/register", registerJson(email, handle, "Aiko")).andExpect(status().isCreated());
        assertThat(browser.cookie("XSRF-TOKEN")).isNotBlank().isNotEqualTo(before);
    }

    @Test
    void privateEndpointsAnswer401WhenSignedOut() throws Exception {
        browser.get("/api/v1/bucket-list").andExpect(status().isUnauthorized());
    }

    private static String registerJson(String email, String handle, String displayName) {
        return registerJson(email, handle, displayName, "correct horse battery");
    }

    private static String registerJson(String email, String handle, String displayName, String password) {
        return """
                {"email":"%s","handle":"%s","displayName":"%s","password":"%s"}
                """.formatted(email, handle, displayName, password);
    }

    private static String loginJson(String email, String password) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
    }
}
