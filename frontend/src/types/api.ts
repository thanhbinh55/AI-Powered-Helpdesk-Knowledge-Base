/**
 * Canonical REST API Contracts & DTOs aligned 100% with Template 2 (Sections 2.4, 3.3, 4.2, 5.2).
 *
 * All 4 members import from `src/types/api.ts` (or `src/types/index.ts`) when calling Backend `/api/v1/*`.
 */

// ==========================================
// 1. Common API Envelopes & Error Codes
// ==========================================

export interface ApiResponse<T> {
  data: T;
}

export interface PageMetadata {
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PageResponse<T> {
  data: T[];
  page: PageMetadata;
}

export interface CursorMetadata {
  size: number;
  hasNext: boolean;
  nextCursor?: string | null;
  totalElements?: number | null;
}

export interface CursorPageResponse<T> {
  data: T[];
  page: CursorMetadata;
}

export type BackendErrorCode =
  | 'VALIDATION_FAILED'
  | 'MALFORMED_JSON'
  | 'INVALID_REQUEST'
  | 'UNSUPPORTED_SCANNED_PDF'
  | 'OCR_NO_TEXT'
  | 'OCR_PAGE_LIMIT_EXCEEDED'
  | 'OCR_FAILED'
  | 'UNSUPPORTED_FILE_TYPE'
  | 'FILE_TOO_LARGE'
  | 'UNAUTHORIZED'
  | 'INVALID_CREDENTIALS'
  | 'TOKEN_EXPIRED'
  | 'REFRESH_TOKEN_REVOKED'
  | 'FORBIDDEN'
  | 'ACCOUNT_DISABLED'
  | 'ACCOUNT_LOCKED' // HTTP 423, details.lockedUntil is an ISO timestamp
  | 'RESOURCE_NOT_FOUND'
  | 'METHOD_NOT_ALLOWED'
  | 'UNSUPPORTED_MEDIA_TYPE'
  | 'CONFLICT'
  | 'EMAIL_ALREADY_EXISTS'
  | 'TICKET_VERSION_CONFLICT'
  | 'TICKET_ALREADY_CLAIMED'
  | 'INVALID_TICKET_TRANSITION'
  | 'SUGGESTION_NOT_APPLICABLE'
  | 'DOCUMENT_NOT_READY'
  | 'INGESTION_ATTEMPTS_EXHAUSTED'
  | 'AUTH_RATE_LIMITED'
  | 'AI_RATE_LIMITED'
  | 'AI_PROVIDER_ERROR'
  | 'AI_PROVIDER_TIMEOUT'
  | 'INTERNAL_SERVER_ERROR';

export interface ErrorBody {
  code: BackendErrorCode;
  message: string;
  requestId: string;
  timestamp: string;
  details?: Record<string, unknown>;
}

export interface ErrorEnvelope {
  error: ErrorBody;
}

// ==========================================
// 2. Module 1: Identity & Access (SCRUM-35)
// ==========================================

export type UserRole = 'CUSTOMER' | 'AGENT' | 'ADMIN';

export interface UserProfileDto {
  id: string;
  email: string;
  fullName: string;
  role: UserRole;
  enabled: boolean;
  createdAt: string;
  updatedAt?: string;
}


export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthTokenResponse {
  accessToken: string;
  expiresInSeconds: number;
  user: UserProfileDto;
}

export interface UpdateProfileRequest {
  fullName: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export type AgentStatusFilter = 'ACTIVE' | 'INACTIVE' | 'ALL';

export interface AgentSummaryDto extends UserProfileDto {
  openTicketCount?: number;
  locked?: boolean;
  lockedUntil?: string | null;
}

export interface CreateAgentRequest {
  fullName: string;
  email: string;
  password: string;
}

export interface SetAgentEnabledRequest {
  enabled: boolean;
}

// ==========================================
// 3. Module 2: Ticketing (SCRUM-36)
// ==========================================

export type TicketBackendStatus =
  | 'OPEN'
  | 'IN_PROGRESS'
  | 'WAITING_CUSTOMER'
  | 'RESOLVED'
  | 'CLOSED';

export interface TicketStatusMetricDto {
  status: TicketBackendStatus;
  count: number;
}

export interface TicketAssigneeMetricDto {
  agentId: string;
  agentName: string;
  enabled: boolean;
  count: number;
}

export interface TicketAnalyticsSummaryDto {
  generatedAt: string; // ISO-8601 UTC
  totalTickets: number;
  byStatus: TicketStatusMetricDto[];
  byAssignee: TicketAssigneeMetricDto[];
  unassignedCount: number;
}

export type ManualTicketPriority = 'LOW' | 'NORMAL' | 'HIGH';
export type TicketBackendPriority = ManualTicketPriority | 'URGENT';

export type TicketAction = 'REQUEST_INFO' | 'RESOLVE' | 'CLOSE' | 'REOPEN';

export type MessageVisibility = 'PUBLIC' | 'INTERNAL';

export type TicketEventType =
  | 'TICKET_CREATED'
  | 'CLAIMED'
  | 'ASSIGNED'
  | 'REASSIGNED'
  | 'STATUS_CHANGED'
  | 'PRIORITY_CHANGED';

export interface TicketDto {
  attachmentName?: string | null;
  claimReceipt?: string | null;
  id: string;
  ticketNumber: string;
  subject: string;
  status: TicketBackendStatus;
  priority: TicketBackendPriority;
  version: number;
  requesterId: string;
  requesterName?: string | null;
  assignedAgentId: string | null;
  assignedAgentName?: string | null;
  /** Classification and routing (backend V8); absent on tickets that were not classified. */
  category?: string | null;
  recommendedAgentId?: string | null;
  recommendedAgentName?: string | null;
  createdAt: string;
  updatedAt: string;
  resolvedAt?: string | null;
  closedAt?: string | null;
}

export interface CreateTicketRequest {
  subject: string;
  description: string;
}

export type TicketSort = 'UPDATED_DESC' | 'UPDATED_ASC' | 'CREATED_DESC' | 'CREATED_ASC';

export interface TicketListQuery {
  status?: TicketBackendStatus;
  assignedTo?: 'me' | string;
  q?: string;
  createdFrom?: string;
  createdBefore?: string;
  sort?: TicketSort;
  page?: number;
  size?: number;
}

export interface TicketCursorQuery {
  status?: TicketBackendStatus;
  assignedTo?: 'me' | string;
  q?: string;
  createdFrom?: string;
  createdBefore?: string;
  sort?: TicketSort;
  cursor?: string;
  size?: number;
}

export interface ClaimTicketRequest {
  version: number;
  claimReceipt?: string | null;
}

export interface AssignTicketRequest {
  assignedAgentId: string;
  version: number;
}

export interface TransitionTicketRequest {
  action: TicketAction;
  version: number;
  question?: string;
}

export interface TicketMessageDto {
  id: string;
  ticketId: string;
  authorId: string;
  authorName?: string;
  authorRole: UserRole;
  body: string;
  visibility: MessageVisibility;
  sourceSuggestionId?: string | null;
  createdAt: string;
}

/**
 * Sent to `POST /api/v1/tickets/{id}/messages` (handled by WorkflowController).
 * - Manual message/internal note: omit `suggestionId` (or pass null).
 * - Apply AI suggestion (UC-15): pass `visibility: 'PUBLIC'` and `suggestionId`.
 */
export interface CreateTicketMessageRequest {
  body: string;
  visibility: MessageVisibility;
  suggestionId?: string | null;
}

export interface TicketEventDto {
  id: string;
  ticketId: string;
  actorId: string | null;
  actorName?: string | null;
  eventType: TicketEventType;
  oldValue?: Record<string, unknown> | string | null;
  newValue?: Record<string, unknown> | string | null;
  createdAt: string;
}

export interface TicketStatusChange {
  id: string;
  status: TicketBackendStatus;
  createdAt: string;
}

// ==========================================
// 4. Module 3: Knowledge Base (SCRUM-37)
// ==========================================

export type KnowledgeDocumentStatus =
  | 'UPLOADED'
  | 'PROCESSING'
  | 'READY'
  | 'FAILED'
  | 'ARCHIVED';

export interface KnowledgeDocumentDto {
  id: string;
  title: string;
  originalFilename: string;
  mimeType: string;
  sizeBytes: number;
  status: KnowledgeDocumentStatus;
  published: boolean;
  uploadedBy: string;
  chunkCount?: number;
  failureCode?: string | null;
  /** Backend V7 fields; absent on older servers. */
  category?: string | null;
  tags?: string[];
  viewCount?: number;
  publishedAt?: string | null;
  archivedAt?: string | null;
  createdAt: string;
  updatedAt: string;
}

export const KNOWLEDGE_CATEGORIES = ['Bảo hành', 'Đổi trả', 'TV', 'Tủ lạnh', 'Máy giặt', 'Điện thoại', 'Khác'] as const;

export interface KnowledgeArticleRequest {
  title: string;
  /** Markdown source. */
  content: string;
  category: string;
  tags: string[];
  /** Version the edit started from; the server answers 409 CONFLICT when the article has moved on. */
  expectedVersion?: number;
}

/** What a ticket pre-fills in the article editor. */
export type ArticleDraft = Pick<KnowledgeArticleRequest, 'title' | 'content'>;

export interface KnowledgeVersionDto {
  versionNumber: number;
  title: string;
  content?: string | null;
  createdByName?: string | null;
  createdAt: string;
}

/** Reader votes on a published article; `myVote` is the current user's own choice. */
export interface KnowledgeVotesDto {
  helpfulCount?: number;
  notHelpfulCount?: number;
  myVote?: boolean | null;
}

/** A published web article listed in Hỏi đáp and suggested while a customer writes a ticket. */
export interface PublicArticleDto extends KnowledgeVotesDto {
  documentId: string;
  title: string;
  excerpt: string;
  category?: string | null;
  tags?: string[];
  viewCount?: number;
  updatedAt?: string;
}

export interface KnowledgeDocumentDetailDto extends KnowledgeDocumentDto, KnowledgeVotesDto {
  /** Markdown source of an article written on the web; null for uploaded files. */
  content?: string | null;
  /** Latest saved version of a web-authored article. */
  currentVersion?: number;
  chunks: KnowledgeChunkDto[];
  chunkCount: number;
  chunkPage: PageMetadata;
  attempts: number;
  maxAttempts: number;
}

export interface KnowledgeChunkDto {
  id: string;
  chunkIndex: number;
  pageNumber: number | null;
  content: string;
}

export interface RetrievedChunkDto {
  chunkId: string;
  documentId: string;
  documentTitle: string;
  chunkIndex: number;
  pageNumber?: number | null;
  excerpt: string;
  similarityScore: number;
  category?: string | null;
  tags?: string[];
}

// ==========================================
// 5. Module 4: AI & Workflow (SCRUM-38)
// ==========================================

export type AISuggestionStatus =
  | 'GENERATED'
  | 'INSUFFICIENT_EVIDENCE'
  | 'FAILED'
  | 'APPLIED'
  | 'DISCARDED';

export interface AISuggestionCitationDto {
  sourceId?: string;
  chunkId: string;
  citationOrder: number;
  score?: number | null;
  documentTitle: string;
  excerpt: string;
  pageNumber?: number | null;
}

export type AISuggestionFeedbackRating = 'HELPFUL' | 'NOT_HELPFUL';

export interface AISuggestionFeedbackDto {
  suggestionId: string;
  rating: AISuggestionFeedbackRating;
  createdAt: string;
  updatedAt: string;
}

export interface AISuggestionDto {
  myFeedback?: AISuggestionFeedbackRating | null;
  id: string;
  ticketId: string;
  requestedBy: string;
  requesterName?: string | null;
  status: AISuggestionStatus;
  suggestedText: string | null;
  citations: AISuggestionCitationDto[];
  modelName?: string | null;
  promptVersion: string;
  latencyMs?: number | null;
  errorCode?: string | null;
  createdAt: string;
  appliedAt?: string | null;
}

export interface TicketSummaryDto {
  summary: string;
  keyPoints: string[];
  nextAction: string | null;
}

// ==========================================
// 6. Figma Ver3 Screen Code Mapping (19 Core Screens)
// ==========================================

export type FigmaScreenCode =
  // Module 1: Identity
  | 'I01' // Login (Desktop)
  | 'I02' // Register Customer
  | 'I03' // Customer Profile & Password
  | 'I04' // Agent/Admin Profile & Password
  | 'I05' // Login (Mobile)
  // Module 2: Customer Portal
  | 'C01' // My Tickets List
  | 'C02' // Create Ticket
  | 'C03' // Ticket Detail (In Progress)
  | 'C04' // Ticket Detail (Resolved - Confirm Close / Reopen)
  | 'C05' // Ticket Detail (Closed - Read Only)
  // Module 2 & 4: Agent Workspace & AI Copilot
  | 'A01' // Open Ticket Queue & Claim
  | 'A02' // Ticket Workspace (Copilot Closed)
  | 'A03' // Ticket Workspace (Copilot Generated & Citations / Internal Note)
  | 'A05' // Copilot Generating Loading State
  | 'A06' // Claim Conflict Modal (409)
  | 'A07' // Waiting Customer State
  | 'A11' // AI Suggestion History Drawer
  // Module 3: Knowledge Base
  | 'K01' // Semantic Policy Search
  | 'K02' // Search Empty Result
  | 'K03' // Policy Document Reader
  | 'K04' // Admin Document Management (2 columns: Processing Status & Published Status)
  | 'K05' // Upload Document Modal (PDF/TXT/MD <= 10 MiB)
  | 'K06' // Document Detail / Publish / Archive / Retry
  // Module 1 & 2: Admin Workspace
  | 'D01' // All Tickets & Assign Agent Modal
  | 'D02' // Agent Account Management (Create / Enable / Disable)
  | 'D03'; // Ticket Analytics (PLANNED P1)
