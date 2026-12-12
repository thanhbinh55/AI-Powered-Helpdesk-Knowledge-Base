import { apiClient, refreshAuthSession, setAccessToken } from '../lib/apiClient';
import {
  AgentStatusFilter,
  AgentSummaryDto,
  AuthTokenResponse,
  ChangePasswordRequest,
  CreateAgentRequest,
  LoginRequest,
  PageResponse,
  SetAgentEnabledRequest,
  UpdateProfileRequest,
  UserProfileDto,
} from '../types/api';

type EmailRequestAccepted = { retryAfterSeconds: number };

let activeLogout: Promise<void> | null = null;

/**
 * Module 1: Identity & Access API Service (SCRUM-35 - Ngô Viết Thanh Bình)
 * Aligned with Template 2 Section 3.3.1 & Section 5.2.1 / 5.2.6.2.
 */
export const identityApi = {
  /** UC-01 (Flow A) - Screen I02: Register new CUSTOMER account */
  async register(payload: { fullName: string; email: string }): Promise<EmailRequestAccepted | undefined> {
    return apiClient.post<EmailRequestAccepted>('/api/v1/auth/register', payload, {
      skipAuthRefresh: true,
    });
  },

  requestEmail(action: 'resend-verification' | 'forgot-password', email: string) {
    return apiClient.post<EmailRequestAccepted | undefined>(`/api/v1/auth/${action}`, { email }, { skipAuthRefresh: true });
  },

  completeEmail(action: 'verify-email' | 'reset-password', token: string, password: string, confirmPassword: string) {
    return apiClient.post<void>(`/api/v1/auth/${action}`, { token, password, confirmPassword }, { skipAuthRefresh: true });
  },

  /** UC-01 (Flow B) - Screen I01/I05: Login and store accessToken in memory */
  async login(payload: LoginRequest): Promise<AuthTokenResponse> {
    const res = await apiClient.post<AuthTokenResponse>('/api/v1/auth/login', payload, {
      skipAuthRefresh: true,
    });
    if (res?.accessToken) {
      setAccessToken(res.accessToken);
    }
    return res;
  },

  /** UC-02 - Rotate Refresh Cookie & issue new Access Token (single-flight safe for StrictMode) */
  async refresh(): Promise<AuthTokenResponse> {
    return refreshAuthSession();
  },

  /** UC-02 - Screen I03/I04: Logout & revoke active Refresh Session */
  logout(): Promise<void> {
    // Manual logout can overlap with automatic session termination.
    if (!activeLogout) {
      activeLogout = apiClient.post<void>('/api/v1/auth/logout', undefined, {
        skipAuthRefresh: true,
        signal: AbortSignal.timeout(10_000),
      }).finally(() => {
        activeLogout = null;
        setAccessToken(null);
      });
    }
    return activeLogout;
  },

  /** UC-03 - Screen I03/I04: Get current user profile */
  async getMyProfile(): Promise<UserProfileDto> {
    return apiClient.get<UserProfileDto>('/api/v1/users/me');
  },

  /** UC-03 - Screen I03/I04: Update current user fullName */
  async updateMyProfile(payload: UpdateProfileRequest): Promise<UserProfileDto> {
    return apiClient.patch<UserProfileDto>('/api/v1/users/me', payload);
  },

  /** UC-03 - Screen I03/I04: Change current user password */
  async changeMyPassword(payload: ChangePasswordRequest): Promise<void> {
    await apiClient.put<void>('/api/v1/users/me/password', payload);
  },

  /** UC-04 - Screen D02: Admin lists Support Agents */
  async listAgents(
    status: AgentStatusFilter = 'ALL',
    page = 0,
    size = 20,
    q?: string,
    signal?: AbortSignal
  ): Promise<PageResponse<AgentSummaryDto>> {
    const params = new URLSearchParams({
      status,
      page: String(page),
      size: String(size),
    });
    if (q && q.trim()) params.set('q', q.trim());
    return apiClient.getPage<AgentSummaryDto>(`/api/v1/admin/agents?${params.toString()}`, { signal });
  },

  /** UC-04 - Screen D02-Thêm: Admin creates new Support Agent */
  async createAgent(payload: CreateAgentRequest): Promise<AgentSummaryDto> {
    return apiClient.post<AgentSummaryDto>('/api/v1/admin/agents', payload);
  },

  /** UC-04 & BR-16 - Screen D02-Vô hiệu hóa: Enable/Disable Agent & immediately revoke sessions */
  async setAgentEnabled(agentId: string, payload: SetAgentEnabledRequest): Promise<AgentSummaryDto> {
    return apiClient.patch<AgentSummaryDto>(`/api/v1/admin/agents/${agentId}/enabled`, payload);
  },

  /** SCRUM-68 - Admin manually unlocks a locked account immediately */
  async unlockUser(userId: string): Promise<UserProfileDto> {
    return apiClient.post<UserProfileDto>(`/api/v1/admin/users/${userId}/unlock`);
  },
};
