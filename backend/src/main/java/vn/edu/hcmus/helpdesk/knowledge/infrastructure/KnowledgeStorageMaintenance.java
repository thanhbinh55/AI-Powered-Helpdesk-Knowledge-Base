package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;

/** Reconciles source files left by an upload interrupted before its DB commit. */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class KnowledgeStorageMaintenance {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeStorageMaintenance.class);
    private final LocalPrivateFileStorageAdapter storage;
    private final KnowledgeDocumentRepository documents;

    /** Keeps recent files to allow requests in flight to finish before reconciliation. */
    @Scheduled(initialDelay = 3600000, fixedDelay = 3600000)
    public void removeOrphans() {
        try {
            storage.removeOrphans(new HashSet<>(documents.findStorageKeys()),
                    Instant.now().minus(Duration.ofDays(1)));
        } catch (IOException exception) {
            log.warn("Private document storage reconciliation failed");
        }
    }
}
