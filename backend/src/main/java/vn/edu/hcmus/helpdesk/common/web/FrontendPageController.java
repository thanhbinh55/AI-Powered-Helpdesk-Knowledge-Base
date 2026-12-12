package vn.edu.hcmus.helpdesk.common.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@RestController
public class FrontendPageController {
    private static final MediaType JAVASCRIPT = MediaType.parseMediaType("text/javascript;charset=UTF-8");
    private static final String RECOVER_ENTRY = """
            const page = new URL(window.location.href);
            const entry = new URL(import.meta.url).pathname.split('/').pop();
            if (page.searchParams.get('clarune-reload') !== entry) {
                page.searchParams.set('clarune-reload', entry);
                window.location.replace(page.href);
            } else {
                const root = document.getElementById('root');
                if (root) root.textContent = 'Không thể tải giao diện Clarune. Vui lòng mở lại trang.';
            }
            """;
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
    // An HTML page cached before the no-store rollout can still request an old Vite entry.
    @GetMapping("/assets/{file:index-[A-Za-z0-9_-]+\\.js}")
    public ResponseEntity<Resource> frontendEntry(@PathVariable String file) {
        Resource entry = new ClassPathResource("static/assets/" + file);
        if (entry.isReadable()) {
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                    .contentType(JAVASCRIPT).body(entry);
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(JAVASCRIPT)
                .body(new ByteArrayResource(RECOVER_ENTRY.getBytes(StandardCharsets.UTF_8)));
    }
}
