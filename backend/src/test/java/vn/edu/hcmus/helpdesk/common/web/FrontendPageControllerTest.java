package vn.edu.hcmus.helpdesk.common.web;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FrontendPageControllerTest {
    @ParameterizedTest
    @ValueSource(strings = {"/", "/index.html"})
    void returnsCurrentHtmlEvenWhenBrowserSendsOldCacheValidators(String path) throws Exception {
        String html = "<!doctype html><title>Clarune</title><script src=\"/assets/index-current.js\"></script>";
        var index = new ByteArrayResource(html.getBytes(StandardCharsets.UTF_8));
        var mvc = MockMvcBuilders.standaloneSetup(new FrontendPageController(index)).build();

        mvc.perform(get(path)
                        .header(HttpHeaders.IF_MODIFIED_SINCE, "Fri, 01 Feb 1980 00:00:00 GMT")
                        .header(HttpHeaders.IF_NONE_MATCH, "\"previous\""))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().doesNotExist(HttpHeaders.LAST_MODIFIED))
                .andExpect(header().doesNotExist(HttpHeaders.ETAG))
                .andExpect(content().string(html));
    }
}
