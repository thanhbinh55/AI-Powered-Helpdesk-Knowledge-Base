package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.hcmus.helpdesk.knowledge.api.PublicArticleDto;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Projects public articles and votes in one statement, without loading full Markdown or internal metadata. */
@Repository
@RequiredArgsConstructor
public class KnowledgePublicSearchRepository {
    private static final String PUBLIC_DOCUMENTS = """
            WITH public_documents AS (
                SELECT id, title, category, tags, view_count, updated_at, current_version
                FROM knowledge_documents
                WHERE source_type = 'WEB_EDITOR' AND status = 'READY' AND published = true
                  AND (CAST(:category AS text) IS NULL OR lower(category) = lower(CAST(:category AS text)))
            )
            """;
    private static final String NEWEST = """
            , selected_articles AS (
                SELECT d.id AS document_id, d.title, left(coalesce(c.content, ''), 500) AS excerpt,
                       d.category, d.tags, d.view_count, d.updated_at
                FROM public_documents d
                LEFT JOIN LATERAL (
                    SELECT content FROM knowledge_chunks
                    WHERE document_id = d.id AND document_version = d.current_version
                    ORDER BY chunk_index, id LIMIT 1
                ) c ON true
                ORDER BY d.updated_at DESC, d.id LIMIT :limit
            )
            """;
    private static final String HYBRID = """
            , ts_q AS (
                SELECT websearch_to_tsquery('simple'::regconfig, :query) AS q
            ), vector_candidates AS (
                SELECT c.id, c.document_id, c.chunk_index, c.content,
                       greatest(0.0, least(1.0, 1 - (c.embedding <=> CAST(:vector AS vector)))) AS vec_sim
                FROM knowledge_chunks c JOIN public_documents d ON d.id = c.document_id
                WHERE c.document_version = d.current_version
                  AND 1 - (c.embedding <=> CAST(:vector AS vector)) >= :minSimilarity
                ORDER BY c.embedding <=> CAST(:vector AS vector), c.id
                LIMIT :candidateLimit
            ), fts_candidates AS (
                SELECT c.id, c.document_id, c.chunk_index, c.content,
                       greatest(0.0, least(1.0, 1 - (c.embedding <=> CAST(:vector AS vector)))) AS vec_sim
                FROM knowledge_chunks c
                JOIN public_documents d ON d.id = c.document_id
                CROSS JOIN ts_q
                WHERE c.document_version = d.current_version
                  AND (
                      to_tsvector('simple'::regconfig, c.content) @@ ts_q.q
                      OR to_tsvector('simple'::regconfig, d.title) @@ ts_q.q
                      OR EXISTS (
                          SELECT 1 FROM unnest(d.tags) AS tag_item
                          WHERE to_tsvector('simple'::regconfig, tag_item) @@ ts_q.q
                      )
                  )
                LIMIT :candidateLimit
            ), merged_candidates AS (
                SELECT id, document_id, chunk_index, content, vec_sim FROM vector_candidates
                UNION
                SELECT id, document_id, chunk_index, content, vec_sim FROM fts_candidates
            ), scored_chunks AS (
                SELECT c.id, c.document_id, c.chunk_index, c.content,
                       0.7 * c.vec_sim
                       + 0.3 * greatest(
                           ts_rank_cd(to_tsvector('simple'::regconfig, c.content), ts_q.q, 32),
                           ts_rank_cd(to_tsvector('simple'::regconfig, d.title), ts_q.q, 32),
                           coalesce((SELECT max(ts_rank_cd(to_tsvector('simple'::regconfig, tag_item), ts_q.q, 32))
                                     FROM unnest(d.tags) AS tag_item), 0.0)
                       ) AS score
                FROM merged_candidates c
                JOIN public_documents d ON d.id = c.document_id
                CROSS JOIN ts_q
            ), ranked_chunks AS (
                SELECT *, row_number() OVER (PARTITION BY document_id ORDER BY score DESC, chunk_index, id) AS position
                FROM scored_chunks WHERE score > 0
            ), selected_articles AS (
                SELECT d.id AS document_id, d.title, left(c.content, 500) AS excerpt,
                       d.category, d.tags, d.view_count, d.updated_at, c.score
                FROM ranked_chunks c JOIN public_documents d ON d.id = c.document_id
                WHERE c.position = 1
                ORDER BY c.score DESC, d.updated_at DESC, d.id LIMIT :limit
            )
            """;
    private static final String WITH_VOTES = """
            SELECT a.document_id, a.title, a.excerpt, a.category, a.tags, a.view_count, a.updated_at,
                   v.helpful_count, v.not_helpful_count, v.my_vote
            FROM selected_articles a
            CROSS JOIN LATERAL (
                SELECT count(*) FILTER (WHERE helpful) AS helpful_count,
                       count(*) FILTER (WHERE NOT helpful) AS not_helpful_count,
                       bool_or(helpful) FILTER (WHERE user_id = :userId) AS my_vote
                FROM knowledge_document_feedback WHERE document_id = a.document_id
            ) v
            """;
    private final NamedParameterJdbcTemplate db;

    /** Lists latest visible articles without vector computation, retaining deterministic tie order. */
    public List<PublicArticleDto> newest(UUID userId, String category, int limit) {
        var parameters = new MapSqlParameterSource("userId", userId)
                .addValue("category", category, Types.VARCHAR)
                .addValue("limit", limit);
        return db.query(PUBLIC_DOCUMENTS + NEWEST + WITH_VOTES + " ORDER BY a.updated_at DESC, a.document_id",
                parameters, KnowledgePublicSearchRepository::article);
    }

    /** Scores eligible vector/FTS candidates, picks one per document, then applies top-k before vote aggregation. */
    public List<PublicArticleDto> search(UUID userId, String query, String category, float[] vector,
                                         int limit, double minSimilarity) {
        int candidateLimit = Math.min(Math.max(limit * 10, 100), 500);
        var parameters = new MapSqlParameterSource("userId", userId)
                .addValue("category", category, Types.VARCHAR)
                .addValue("limit", limit)
                .addValue("candidateLimit", candidateLimit)
                .addValue("minSimilarity", minSimilarity)
                .addValue("query", query)
                .addValue("vector", Arrays.toString(vector));
        return db.query(PUBLIC_DOCUMENTS + HYBRID + WITH_VOTES + " ORDER BY a.score DESC, a.updated_at DESC, a.document_id",
                parameters, KnowledgePublicSearchRepository::article);
    }

    /** Copies the SQL array into the public projection before releasing its JDBC resource. */
    private static PublicArticleDto article(ResultSet row, int index) throws SQLException {
        var tags = row.getArray("tags");
        try {
            return new PublicArticleDto(row.getObject("document_id", UUID.class), row.getString("title"), row.getString("excerpt"),
                    row.getString("category"), List.of((String[]) tags.getArray()), row.getLong("view_count"),
                    row.getTimestamp("updated_at").toInstant(), row.getLong("helpful_count"), row.getLong("not_helpful_count"),
                    row.getObject("my_vote", Boolean.class));
        } finally { tags.free(); }
    }
}
