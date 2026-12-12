package vn.edu.hcmus.helpdesk.common.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FrontendPageController {
    private final Resource index;

    public FrontendPageController(@Value("classpath:/static/index.html") Resource index) {
        this.index = index;
    }

    @GetMapping(value = {"/", "/index.html"}, produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<Resource> index() {
        if (!index.isReadable()) return ResponseEntity.notFound().build();

        // Old HTML points to asset hashes that may no longer exist after a deploy.
        // Avoid both storing the entry page and validating it by the jar entry's timestamp.
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
                .body(index);
    }
}
