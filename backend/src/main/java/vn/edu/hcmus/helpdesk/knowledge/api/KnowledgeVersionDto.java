package vn.edu.hcmus.helpdesk.knowledge.api;

import java.time.Instant;

/** Staff-only version history with the exact property names consumed by PR #36. */
public record KnowledgeVersionDto(int versionNumber, String title, String content,
                                  String createdByName, Instant createdAt) {}
