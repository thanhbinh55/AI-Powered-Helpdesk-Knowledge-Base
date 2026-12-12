import { apiClient } from '../lib/apiClient';
import type { TicketAnalyticsSummaryDto } from '../types/api';

export function getTicketSummary(signal?: AbortSignal): Promise<TicketAnalyticsSummaryDto> {
  return apiClient.get<TicketAnalyticsSummaryDto>('/api/v1/admin/analytics/tickets/summary', { signal });
}
