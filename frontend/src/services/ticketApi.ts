import { apiClient } from '../lib/apiClient';
import {
  AssignTicketRequest,
  ClaimTicketRequest,
  CreateTicketMessageRequest,
  CreateTicketRequest,
  CursorPageResponse,
  ManualTicketPriority,
  PageResponse,
  TicketCursorQuery,
  TicketDto,
  TicketEventDto,
  TicketListQuery,
  TicketMessageDto,
  TicketStatusChange,
  TransitionTicketRequest,
} from '../types/api';

function buildTicketQueryParams(query: TicketListQuery | TicketCursorQuery) {
  const params = new URLSearchParams();
  if (query.status) params.set('status', query.status);
  if (query.assignedTo) params.set('assignedTo', query.assignedTo);
  if (query.q) params.set('q', query.q);
  if (query.createdFrom) params.set('createdFrom', query.createdFrom);
  if (query.createdBefore) params.set('createdBefore', query.createdBefore);
  if (query.sort) params.set('sort', query.sort);
  return params;
}

/**
 * Module 2: Ticketing API Service (SCRUM-36 - Nguyễn Đức Lãm)
 * Aligned with Template 2 Section 3.3.2 & Section 5.2.2 / 5.2.3 / 5.2.6.1.
 */
export const ticketApi = {
  /** UC-05 - Screen C02: Customer creates new support ticket (default OPEN, NORMAL) */
  async createTicket(payload: CreateTicketRequest, file?: File): Promise<TicketDto> {
    if (file) {
      const form = new FormData();
      form.set('subject', payload.subject);
      form.set('description', payload.description);
      form.set('file', file);
      return apiClient.post<TicketDto>('/api/v1/tickets', form);
    }
    return apiClient.post<TicketDto>('/api/v1/tickets', payload);
  },

  async downloadAttachment(ticketId: string): Promise<Blob> {
    return apiClient.download(`/api/v1/tickets/${ticketId}/attachment`);
  },

  /** UC-06 - Screens C01, A01, D01: Filter and order tickets before pagination. */
  async listTickets(query: TicketListQuery = {}): Promise<PageResponse<TicketDto>> {
    const params = buildTicketQueryParams(query);
    params.set('page', String(query.page ?? 0));
    params.set('size', String(query.size ?? 20));
    return apiClient.getPage<TicketDto>(`/api/v1/tickets?${params.toString()}`);
  },

  /** UC-06 - Cursor-based ticket feed for customer portal and agent queues. */
  async listTicketsCursor(query: TicketCursorQuery = {}, signal?: AbortSignal): Promise<CursorPageResponse<TicketDto>> {
    const params = buildTicketQueryParams(query);
    if (query.cursor) params.set('cursor', query.cursor);
    params.set('size', String(query.size ?? 12));
    return apiClient.getCursorPage<TicketDto>(`/api/v1/tickets/cursor?${params.toString()}`, { signal });
  },

  /** UC-06 - Screens C03..C05, A02, D-Detail: Get ticket detail (includes current optimistic version) */
  async getTicket(ticketId: string): Promise<TicketDto> {
    return apiClient.get<TicketDto>(`/api/v1/tickets/${ticketId}`);
  },

  /**
   * UC-07 (Flow A) - Screen A01 / A06: Agent claims an OPEN ticket.
   * Echo the receipt from the OPEN ticket so a stale screen gets a conflict after another Agent claims it.
   */
  async claimTicket(ticketId: string, payload: ClaimTicketRequest): Promise<TicketDto> {
    return apiClient.post<TicketDto>(`/api/v1/tickets/${ticketId}/claim`, payload);
  },

  /**
   * UC-07 (Flow B) - Screen D01-Phân công: Admin assigns or reassigns an active agent.
   * Sends `{ assignedAgentId, version }`; throws 409 TICKET_VERSION_CONFLICT if stale.
   */
  async assignTicket(ticketId: string, payload: AssignTicketRequest): Promise<TicketDto> {
    return apiClient.patch<TicketDto>(`/api/v1/tickets/${ticketId}/assignment`, payload);
  },

  /** US-15 - Change priority independently of the ticket workflow. */
  async updatePriority(ticketId: string, priority: ManualTicketPriority, version: number): Promise<TicketDto> {
    return apiClient.patch<TicketDto>(`/api/v1/tickets/${ticketId}/priority`, { priority, version });
  },

  /**
   * UC-09 - Screens C04, A02, A07: Execute state machine transition (REQUEST_INFO, RESOLVE, CLOSE, REOPEN).
   * Sends `{ action, version }`; throws 409 INVALID_TICKET_TRANSITION / TICKET_VERSION_CONFLICT.
   */
  async transitionTicket(ticketId: string, payload: TransitionTicketRequest): Promise<TicketDto> {
    return apiClient.post<TicketDto>(`/api/v1/tickets/${ticketId}/transitions`, payload);
  },

  /** UC-08 - Screens C03, A02, D-Detail: List messages (Customer only receives PUBLIC messages) */
  async listMessages(ticketId: string): Promise<TicketMessageDto[]> {
    return apiClient.get<TicketMessageDto[]>(`/api/v1/tickets/${ticketId}/messages`);
  },

  /**
   * UC-08 & UC-15 - Screens C03, A02, A03: Post public reply or internal note.
   * Note: On Backend, `POST /api/v1/tickets/{id}/messages` is routed to `WorkflowController`
   * to keep one-way DAG dependencies when `suggestionId` is provided.
   */
  async postMessage(ticketId: string, payload: CreateTicketMessageRequest): Promise<TicketMessageDto> {
    return apiClient.post<TicketMessageDto>(`/api/v1/tickets/${ticketId}/messages`, payload);
  },

  /** UC-10 - Screens A02, D-Detail: List immutable audit events for a ticket */
  async listEvents(ticketId: string): Promise<TicketEventDto[]> {
    return apiClient.get<TicketEventDto[]>(`/api/v1/tickets/${ticketId}/events`);
  },

  async listStatusChanges(ticketId: string): Promise<TicketStatusChange[]> {
    return apiClient.get<TicketStatusChange[]>(`/api/v1/tickets/${ticketId}/status-changes`);
  },
};
