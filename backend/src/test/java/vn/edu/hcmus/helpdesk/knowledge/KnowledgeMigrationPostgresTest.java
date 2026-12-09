package vn.edu.hcmus.helpdesk.knowledge;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Runs real Flyway upgrades in disposable schemas without cleaning the application schema. */
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class KnowledgeMigrationPostgresTest {
    private final String schema = "ka_migration_" + UUID.randomUUID().toString().replace("-", "");
    private DriverManagerDataSource source;
    private JdbcTemplate admin;
    private JdbcTemplate db;

    @BeforeEach
    void createSchema() {
        source = new DriverManagerDataSource(System.getenv("DB_URL"), System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"));
        admin = new JdbcTemplate(source);
        admin.execute("CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public");
        admin.execute("CREATE SCHEMA " + schema);
        var properties = new Properties();
        properties.setProperty("currentSchema", schema + ",public");
        source.setConnectionProperties(properties);
        db = new JdbcTemplate(source);
    }

    @AfterEach
    void dropOnlyTestSchema() {
        if (admin != null) admin.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }

    /** Keeps the shared pgvector type visible when Flyway selects the disposable default schema. */
    private Flyway migrateTo(String version) {
        var flyway = Flyway.configure().dataSource(source).schemas(schema).defaultSchema(schema)
                .target(MigrationVersion.fromVersion(version)).callbacks(new Callback() {
                    @Override public boolean supports(Event event, Context context) { return event == Event.BEFORE_EACH_MIGRATE; }
                    @Override public boolean canHandleInTransaction(Event event, Context context) { return true; }
                    @Override public String getCallbackName() { return "test-schema-search-path"; }
                    @Override public void handle(Event event, Context context) {
                        try (var statement = context.getConnection().createStatement()) {
                            statement.execute("SET search_path TO " + schema + ", public");
                        } catch (SQLException exception) { throw new IllegalStateException(exception); }
                    }
                }).load();
        flyway.migrate();
        return flyway;
    }

    @Test
    void freshMigrationCreatesAuthoringTablesAndFtsIndex() {
        var flyway = migrateTo("9");
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("9");
        assertThat(db.queryForObject("select count(*) from flyway_schema_history where success and version = '9'", Integer.class)).isEqualTo(1);
        assertThat(db.queryForList("select table_name from information_schema.tables where table_schema=?", String.class, schema))
                .contains("knowledge_document_versions", "knowledge_document_feedback");
        assertThat(db.queryForList("select column_name from information_schema.columns where table_schema=? and table_name='knowledge_document_versions'", String.class, schema))
                .contains("published_at");
        var indexes = db.queryForList("select indexname from pg_indexes where schemaname=?", String.class, schema);
        assertThat(indexes).contains(
                "idx_knowledge_chunks_content_fts",
                "idx_knowledge_documents_title_fts",
                "idx_knowledge_ingestion_jobs_doc_created",
                "idx_knowledge_chunks_doc_ver_idx",
                "idx_knowledge_documents_public_listing",
                "idx_knowledge_chunks_embedding_hnsw");
        String index = db.queryForObject("select indexdef from pg_indexes where schemaname=? and indexname='idx_knowledge_chunks_content_fts'", String.class, schema);
        assertThat(index).contains("USING gin", "to_tsvector('simple'::regconfig, content)");
        var fixture = seedLegacyRows();
        assertThat(db.queryForObject("select id from knowledge_chunks where to_tsvector('simple'::regconfig,content) @@ websearch_to_tsquery('simple'::regconfig,?)",
                UUID.class, "HDMI")).isEqualTo(fixture.chunk());
    }

    @Test
    void upgradeFromV6PreservesSourceChunksJobsAndCitationSnapshots() {
        migrateTo("6");
        var fixture = seedLegacyRows();
        Map<String, Object> document = db.queryForMap("select * from knowledge_documents where id=?", fixture.document());
        Map<String, Object> chunk = db.queryForMap("select * from knowledge_chunks where id=?", fixture.chunk());
        Map<String, Object> job = db.queryForMap("select * from knowledge_ingestion_jobs where document_id=?", fixture.document());
        Map<String, Object> citation = db.queryForMap("select * from ai_suggestion_sources where chunk_id=?", fixture.chunk());
        migrateTo("9");
        assertThat(db.queryForMap("select * from knowledge_documents where id=?", fixture.document())).containsAllEntriesOf(document);
        assertThat(db.queryForMap("select * from knowledge_chunks where id=?", fixture.chunk())).containsAllEntriesOf(chunk);
        assertThat(db.queryForMap("select * from knowledge_ingestion_jobs where document_id=?", fixture.document())).isEqualTo(job);
        assertThat(db.queryForMap("select * from ai_suggestion_sources where chunk_id=?", fixture.chunk())).isEqualTo(citation);
        assertThat(db.queryForMap("select source_type,current_version,view_count,cardinality(tags) as tag_count,markdown_content from knowledge_documents where id=?", fixture.document()))
                .containsEntry("source_type", "UPLOAD").containsEntry("current_version", 1)
                .containsEntry("view_count", 0L).containsEntry("tag_count", 0).containsEntry("markdown_content", null);
        assertThat(db.queryForObject("select document_version from knowledge_chunks where id=?", Integer.class, fixture.chunk())).isEqualTo(1);
        assertThat(db.queryForObject("select count(*) from knowledge_document_versions", Integer.class)).isZero();
    }

    @Test
    void versionsKeepTheOriginalChunkUniqueKeyAndCitationForeignKey() {
        migrateTo("9");
        var fixture = seedLegacyRows();
        reject("insert into knowledge_chunks(id,document_id,chunk_index,document_version,content,embedding) values(?,?,0,2,'new version',cast(? as vector))",
                UUID.randomUUID(), fixture.document(), vector());
        reject("delete from knowledge_chunks where id=?", fixture.chunk());
        UUID next = UUID.randomUUID();
        db.update("insert into knowledge_chunks(id,document_id,chunk_index,document_version,content,embedding) values(?,?,1,2,'new version',cast(? as vector))",
                next, fixture.document(), vector());
        assertThat(db.queryForList("select chunk_index from knowledge_chunks where document_id=? order by chunk_index", Integer.class, fixture.document())).containsExactly(0, 1);
        assertThat(db.queryForObject("select document_version from knowledge_chunks where id=?", Integer.class, next)).isEqualTo(2);
        UUID article = webArticle(fixture.user());
        String insert = "insert into knowledge_document_versions(id,document_id,version_no,title,markdown_content,edited_by) values(?,?,?,'TV policy','# TV',?)";
        db.update(insert, UUID.randomUUID(), article, 1, fixture.user());
        reject(insert, UUID.randomUUID(), article, 1, fixture.user());
        reject(insert, UUID.randomUUID(), article, 0, fixture.user());
        reject(insert, UUID.randomUUID(), article, 2, UUID.randomUUID());
        reject(insert, UUID.randomUUID(), UUID.randomUUID(), 2, fixture.user());
    }

    @Test
    void feedbackPrimaryKeyAndForeignKeysPreventDuplicateOrOrphanVotes() {
        migrateTo("9");
        var fixture = seedLegacyRows();
        String insert = "insert into knowledge_document_feedback(document_id,user_id,helpful) values(?,?,?)";
        db.update(insert, fixture.document(), fixture.user(), true);
        reject(insert, fixture.document(), fixture.user(), false);
        reject(insert, fixture.document(), UUID.randomUUID(), true);
        reject(insert, UUID.randomUUID(), fixture.user(), true);
        db.update("delete from knowledge_document_feedback where document_id=?", fixture.document());
        reject(insert, fixture.document(), fixture.user(), null);
    }

    @Test
    void sourceMetricsAndExistingStorageConstraintsRemainEnforced() {
        migrateTo("9");
        var fixture = seedLegacyRows();
        UUID document = fixture.document();
        reject("update knowledge_documents set source_type='OTHER' where id=?", document);
        reject("update knowledge_documents set source_type='WEB_EDITOR' where id=?", document);
        reject("update knowledge_documents set markdown_content='# uploaded' where id=?", document);
        reject("update knowledge_documents set current_version=0 where id=?", document);
        reject("update knowledge_documents set view_count=-1 where id=?", document);
        reject("update knowledge_documents set tags=null where id=?", document);
        reject("update knowledge_documents set storage_key=null where id=?", document);
        reject("update knowledge_documents set size_bytes=10485761 where id=?", document);
        reject("update knowledge_chunks set document_version=0 where id=?", fixture.chunk());
        UUID article = webArticle(fixture.user());
        reject("update knowledge_documents set storage_key=(select storage_key from knowledge_documents where id=?) where id=?", document, article);
        reject("update knowledge_documents set markdown_content=null where id=?", article);
    }

    /** Uses autocommit connections so an expected constraint failure cannot poison later assertions. */
    private void reject(String sql, Object... parameters) {
        assertThatThrownBy(() -> db.update(sql, parameters)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private UUID webArticle(UUID user) {
        UUID id = UUID.randomUUID();
        db.update("insert into knowledge_documents(id,title,original_filename,storage_key,mime_type,size_bytes,content_hash,status,uploaded_by,source_type,markdown_content) "
                        + "values(?,'TV article','article.md',?,'text/markdown',4,?,'UPLOADED',?,'WEB_EDITOR','# TV')",
                id, UUID.randomUUID().toString(), "b".repeat(64), user);
        return id;
    }

    /** Seeds all legacy FK links before V7, including a real source snapshot and completed job. */
    private LegacyFixture seedLegacyRows() {
        UUID user = UUID.randomUUID(), document = UUID.randomUUID(), chunk = UUID.randomUUID();
        UUID ticket = UUID.randomUUID(), suggestion = UUID.randomUUID();
        db.update("insert into users(id,email,password_hash,full_name,role) values(?,?,'fixture','Admin','ADMIN')", user, user + "@example.test");
        db.update("insert into tickets(id,ticket_number,requester_id,subject,status) values(?,?,?,'TV support','OPEN')", ticket, "KA-" + ticket.toString().substring(0, 12), user);
        db.update("insert into knowledge_documents(id,title,original_filename,storage_key,mime_type,size_bytes,content_hash,status,published,uploaded_by,published_at) "
                        + "values(?,'TV policy','policy.md',?,'text/markdown',12,?,'READY',true,?,now())",
                document, UUID.randomUUID().toString(), "a".repeat(64), user);
        db.update("insert into knowledge_chunks(id,document_id,chunk_index,page_number,content,embedding) values(?,?,0,2,'Check TV HDMI sound',cast(? as vector))",
                chunk, document, vector());
        db.update("insert into knowledge_ingestion_jobs(id,document_id,status,attempts) values(?,?,'COMPLETED',1)", UUID.randomUUID(), document);
        db.update("insert into ai_suggestions(id,ticket_id,requested_by,status,suggested_text,prompt_version) values(?,?,?,'GENERATED','Check HDMI [1]','phase2-fixture')",
                suggestion, ticket, user);
        db.update("insert into ai_suggestion_sources(id,suggestion_id,chunk_id,citation_order,score,document_title_snapshot,excerpt_snapshot,page_number_snapshot) "
                        + "values(?,?,?,1,0.95,'TV policy','Check TV HDMI sound',2)", UUID.randomUUID(), suggestion, chunk);
        return new LegacyFixture(user, document, chunk);
    }

    private static String vector() { return "[1" + ",0".repeat(767) + "]"; }
    private record LegacyFixture(UUID user, UUID document, UUID chunk) {}
}
