package com.wanderlist.support;

import jakarta.servlet.http.Cookie;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Drives MockMvc the way the SPA's browser does: keeps cookies between requests and
 * echoes the XSRF-TOKEN cookie in the X-XSRF-TOKEN header on unsafe requests.
 */
public class BrowserSession {

    private final MockMvc mvc;
    private final Map<String, String> cookies = new LinkedHashMap<>();

    public BrowserSession(MockMvc mvc) {
        this.mvc = mvc;
    }

    public ResultActions get(String path) throws Exception {
        return send(MockMvcRequestBuilders.get(path));
    }

    public ResultActions postJson(String path, String json) throws Exception {
        return send(withCsrf(MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(json)));
    }

    public ResultActions post(String path) throws Exception {
        return send(withCsrf(MockMvcRequestBuilders.post(path)));
    }

    /** POST without the CSRF header, to prove it is required. */
    public ResultActions postJsonWithoutCsrf(String path, String json) throws Exception {
        return send(MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public String cookie(String name) {
        return cookies.get(name);
    }

    private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) {
        String token = cookies.get("XSRF-TOKEN");
        return token == null ? request : request.header("X-XSRF-TOKEN", token);
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        if (!cookies.isEmpty()) {
            request.cookie(cookies.entrySet().stream()
                    .map(e -> new Cookie(e.getKey(), e.getValue()))
                    .toArray(Cookie[]::new));
        }
        ResultActions result = mvc.perform(request);
        for (Cookie cookie : result.andReturn().getResponse().getCookies()) {
            if (cookie.getMaxAge() == 0 || cookie.getValue() == null || cookie.getValue().isEmpty()) {
                cookies.remove(cookie.getName());
            } else {
                cookies.put(cookie.getName(), cookie.getValue());
            }
        }
        return result;
    }
}
