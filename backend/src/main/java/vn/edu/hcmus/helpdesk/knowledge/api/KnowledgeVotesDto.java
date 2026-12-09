package vn.edu.hcmus.helpdesk.knowledge.api;

/** Aggregate votes plus the authenticated reader's own nullable choice. */
public record KnowledgeVotesDto(long helpfulCount, long notHelpfulCount, Boolean myVote) {}
