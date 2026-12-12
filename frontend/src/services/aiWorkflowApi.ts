import { apiClient } from '../lib/apiClient';
import {
  AISuggestionDto,
  AISuggestionFeedbackDto,
  AISuggestionFeedbackRating,
  TicketMessageDto,
  TicketSummaryDto,
} from '../types/api';

/**
 * Module 4: AI Copilot & Workflow Orchestration API Service (SCRUM-38 - Nguyễn Gia Phúc)
 * Aligned with Template 2 Section 3.3.4 & Section 5.2.4.
 */
export const aiWorkflowApi = {
  /**
   * UC-14 - Screens A03, A05, A-AIError: Request AI Copilot to generate a grounded draft reply.
   * Returns AISuggestionDto with status = 'GENERATED' (with citations) or 'INSUFFICIENT_EVIDENCE'.
   */
  async generateSuggestion(ticketId: string): Promise<AISuggestionDto> {
    return apiClient.post<AISuggestionDto>(`/api/v1/tickets/${ticketId}/ai-suggestions`);
  },

  /** SCRUM-67: Create or refresh the AI summary of a ticket's conversation. */
  async summarizeTicket(ticketId: string): Promise<TicketSummaryDto> {
    return apiClient.post<TicketSummaryDto>(`/api/v1/tickets/${ticketId}/ai-summary`);
  },

  /**
   * UC-18 - Screens A11, A13, D-AIHistory: Get suggestion history & immutable source snapshots for a ticket.
   */
  async listSuggestionHistory(ticketId: string): Promise<AISuggestionDto[]> {
    return apiClient.get<AISuggestionDto[]>(`/api/v1/tickets/${ticketId}/ai-suggestions`);
  },

  async submitSuggestionFeedback(
    ticketId: string, suggestionId: string, rating: AISuggestionFeedbackRating,
  ): Promise<AISuggestionFeedbackDto> {
    return apiClient.put<AISuggestionFeedbackDto>(
      `/api/v1/tickets/${ticketId}/ai-suggestions/${suggestionId}/feedback`, { rating });
  },

  async getCitationOrigin(ticketId: string, suggestionId: string, chunkId: string, signal?: AbortSignal): Promise<string | null> {
    return apiClient.get<string | null>(
      `/api/v1/tickets/${ticketId}/ai-suggestions/${suggestionId}/sources/${chunkId}/origin`, { signal });
  },

  /**
   * UC-15 - Screen A03: Agent reviews/edits AI draft and sends it as a PUBLIC reply.
   * Handled by `WorkflowController` (`POST /api/v1/tickets/{id}/messages` with `suggestionId`),
   * which locks Ticket -> AISuggestion, appends TicketMessage, and marks suggestion APPLIED atomically.
   */
  async applySuggestionAndSendReply(
    ticketId: string,
    suggestionId: string,
    editedBody: string
  ): Promise<TicketMessageDto> {
    return apiClient.post<TicketMessageDto>(`/api/v1/tickets/${ticketId}/messages`, {
      body: editedBody,
      visibility: 'PUBLIC',
      suggestionId,
    });
  },

  /**
   * UC-15 - Screen A-DiscardConfirm: Agent discards a GENERATED suggestion (`status -> DISCARDED`).
   * Handled by `WorkflowController` (`POST /api/v1/ai-suggestions/{id}/discard`).
   */
  async discardSuggestion(suggestionId: string): Promise<AISuggestionDto> {
    return apiClient.post<AISuggestionDto>(`/api/v1/ai-suggestions/${suggestionId}/discard`);
  },
};
