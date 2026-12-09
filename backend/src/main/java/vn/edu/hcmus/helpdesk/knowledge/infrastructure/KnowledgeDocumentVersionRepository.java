package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocumentVersion;

import java.util.List;
import java.util.UUID;

public interface KnowledgeDocumentVersionRepository extends JpaRepository<KnowledgeDocumentVersion, UUID> {
    /** Returns immutable snapshots with the newest saved version first. */
    List<KnowledgeDocumentVersion> findByDocumentIdOrderByVersionNoDesc(UUID documentId);
}
