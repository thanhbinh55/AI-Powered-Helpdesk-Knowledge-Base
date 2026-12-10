package vn.edu.hcmus.helpdesk.knowledge;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeChunk;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocument;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocumentVersion;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeSourceType;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeChunkRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeDocumentRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeDocumentVersionRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeFeedbackRepository;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeFeedbackRepository.Votes;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Validates V7 Hibernate mappings and SQL vote storage; each test rolls back its own fixture. */
@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false"}, showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(KnowledgeFeedbackRepository.class)
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeAuthoringMappingPostgresTest {
    @Autowired KnowledgeDocumentRepository documents;
    @Autowired KnowledgeChunkRepository chunks;
    @Autowired KnowledgeDocumentVersionRepository versions;
    @Autowired KnowledgeFeedbackRepository feedback;
    @Autowired EntityManager entities;
    @Autowired JdbcTemplate db;
    private UUID user;

    @BeforeEach
    void account() { user = newUser(); }

    private UUID newUser() {
        UUID id = UUID.randomUUID();
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture','Author','ADMIN')", id, id + "@example.test");
        return id;
    }

    private UUID webArticle() {
        UUID id = UUID.randomUUID();
        db.update("insert into knowledge_documents(id,title,original_filename,storage_key,mime_type,size_bytes,content_hash,status,uploaded_by,"
                        + "source_type,markdown_content,category,tags,current_version,view_count) "
                        + "values(?,'TV article','article.md',?,'text/markdown',4,?,'UPLOADED',?,'WEB_EDITOR','# TV','TV',ARRAY['TV','bảo hành'],2,9)",
                id, UUID.randomUUID().toString(), "a".repeat(64), user);
        return id;
    }

    @Test
    void uploadFactoriesPersistDefaultsInsteadOfOverridingThemWithZeroOrNull() {
        var uploaded = KnowledgeDocument.uploaded("TV policy", "policy.md", UUID.randomUUID().toString(),
                "text/markdown", 4, "a".repeat(64), user, Instant.now());
        documents.saveAndFlush(uploaded);
        var section = KnowledgeChunk.create(uploaded.getId(), 0, null, "# TV", vector(), Instant.now());
        chunks.saveAndFlush(section);
        entities.clear();
        var saved = documents.findById(uploaded.getId()).orElseThrow();
        assertThat(saved.getSourceType()).isEqualTo(KnowledgeSourceType.UPLOAD);
        assertThat(saved.getCurrentVersion()).isEqualTo(1);
        assertThat(saved.getTags()).isEmpty();
        assertThat(saved.getViewCount()).isZero();
        assertThat(saved.getCategory()).isNull();
        assertThat(saved.getMarkdownContent()).isNull();
        assertThat(chunks.findById(section.getId()).orElseThrow().getDocumentVersion()).isEqualTo(1);
        assertThatThrownBy(() -> KnowledgeDocumentVersion.snapshot(saved, user, Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void mapsTextArrayMarkdownMetricsAndVersionedChunkColumns() {
        UUID id = webArticle(), chunk = UUID.randomUUID();
        db.update("insert into knowledge_chunks(id,document_id,chunk_index,document_version,content,embedding) values(?,?,10,2,'# TV',cast(? as vector))",
                chunk, id, "[1" + ",0".repeat(767) + "]");
        var saved = documents.findById(id).orElseThrow();
        assertThat(saved.getSourceType()).isEqualTo(KnowledgeSourceType.WEB_EDITOR);
        assertThat(saved.getCategory()).isEqualTo("TV");
        assertThat(saved.getTags()).containsExactly("TV", "bảo hành");
        assertThat(saved.getMarkdownContent()).isEqualTo("# TV");
        assertThat(saved.getCurrentVersion()).isEqualTo(2);
        assertThat(saved.getViewCount()).isEqualTo(9);
        assertThat(chunks.findById(chunk).orElseThrow()).satisfies(section -> {
            assertThat(section.getChunkIndex()).isEqualTo(10);
            assertThat(section.getDocumentVersion()).isEqualTo(2);
            assertThat(section.getEmbedding()).hasSize(768);
        });
    }

    @Test
    void persistsImmutableVersionSnapshotsAndReadsNewestFirst() {
        UUID id = webArticle();
        var document = documents.findById(id).orElseThrow();
        versions.saveAndFlush(KnowledgeDocumentVersion.snapshot(document, user, Instant.now()));
        db.update("insert into knowledge_document_versions(id,document_id,version_no,title,markdown_content,edited_by) values(?,?,1,'Old title','# Old',?)",
                UUID.randomUUID(), id, user);
        db.update("update knowledge_documents set title='Later title',markdown_content='# Later' where id=?", id);
        entities.clear();
        var history = versions.findByDocumentIdOrderByVersionNoDesc(id);
        assertThat(history).extracting(KnowledgeDocumentVersion::getVersionNo).containsExactly(2, 1);
        assertThat(history.getFirst()).satisfies(version -> {
            assertThat(version.getId()).isNotNull();
            assertThat(version.getDocumentId()).isEqualTo(id);
            assertThat(version.getTitle()).isEqualTo("TV article");
            assertThat(version.getMarkdownContent()).isEqualTo("# TV");
            assertThat(version.getEditedBy()).isEqualTo(user);
            assertThat(version.getCreatedAt()).isNotNull();
        });
        assertThat(documents.findById(id).orElseThrow().getTitle()).isEqualTo("Later title");
    }

    @Test
    void voteUpsertReplacesTheChoiceAndKeepsEachActorsTotalsSeparate() {
        UUID id = webArticle(), other = newUser(), nonVoter = newUser();
        assertThat(feedback.readVotes(id, user)).isEqualTo(new Votes(0, 0, null));
        feedback.upsert(id, user, true);
        feedback.upsert(id, user, true);
        assertThat(feedback.readVotes(id, user)).isEqualTo(new Votes(1, 0, true));
        feedback.upsert(id, other, false);
        feedback.upsert(id, user, false);
        assertThat(feedback.readVotes(id, user)).isEqualTo(new Votes(0, 2, false));
        assertThat(feedback.readVotes(id, nonVoter)).isEqualTo(new Votes(0, 2, null));
        feedback.upsert(id, user, true);
        assertThat(feedback.readVotes(id, user)).isEqualTo(new Votes(1, 1, true));
        assertThat(feedback.readVotes(id, other)).isEqualTo(new Votes(1, 1, false));
        assertThat(db.queryForObject("select count(*) from knowledge_document_feedback where document_id=?", Integer.class, id)).isEqualTo(2);
    }

    private static float[] vector() {
        float[] value = new float[768];
        value[0] = 1;
        return value;
    }
}
