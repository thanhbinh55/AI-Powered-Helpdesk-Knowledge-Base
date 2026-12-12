import {
  ApiResponse,
  AuthTokenResponse,
  BackendErrorCode,
  CursorPageResponse,
  ErrorBody,
  ErrorEnvelope,
  PageResponse,
  UserRole,
} from '../types/api';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

/**
 * Custom error class thrown when backend returns an {@link ErrorEnvelope} (4xx/5xx).
 * Team members can check `err instanceof ApiClientError` and inspect `err.status` / `err.code`
 * (e.g. `err.code === 'TICKET_VERSION_CONFLICT'`, `err.code === 'ACCOUNT_DISABLED'`).
 */
export class ApiClientError extends Error {
  public readonly status: number;
  public readonly code: BackendErrorCode;
  public readonly requestId?: string;
  public readonly retryAfterSeconds?: number;
  public readonly details?: Record<string, unknown>;

  constructor(status: number, body: ErrorBody, retryAfter?: string | null) {
    super(body.message || `HTTP Error ${status}`);
    this.name = 'ApiClientError';
    this.status = status;
    this.code = body.code || 'INTERNAL_SERVER_ERROR';
    this.requestId = body.requestId;
    this.details = body.details;
    this.retryAfterSeconds = retryAfter && /^\d+$/.test(retryAfter) ? Number(retryAfter) : undefined;
  }
}

// In-memory access token storage (Template 2 Section 3.1.4: never persist access JWT in localStorage)
let inMemoryAccessToken: string | null = null;

// Optional dev actor fallback headers for testing modules before login flow is mounted
export interface DevActorHeader {
  userId: string;
  role: UserRole;
  email?: string;
  enabled?: boolean;
}
let devActorHeader: DevActorHeader | null = null;

// Single-flight promise for `/api/v1/auth/refresh`
let activeRefreshPromise: Promise<AuthTokenResponse> | null = null;
let authGeneration = 0;
let refreshBlockedUntil = 0;

export type SessionEndReason = 'DISABLED' | 'EXPIRED';
let sessionEndedHandler: ((reason: SessionEndReason) => void) | null = null;

/** Called once when a signed-in request finds the account disabled or the session gone for good. */
export function setSessionEndedHandler(handler: ((reason: SessionEndReason) => void) | null): void {
  sessionEndedHandler = handler;
}

export function setAccessToken(token: string | null): void {
  authGeneration += 1;
  refreshBlockedUntil = 0;
  inMemoryAccessToken = token;
}

export function getAccessToken(): string | null {
  return inMemoryAccessToken;
}

export function setDevActorHeader(actor: DevActorHeader | null): void {
  devActorHeader = actor;
}

export function getDevActorHeader(): DevActorHeader | null {
  return devActorHeader;
}

function refreshEndReason(error: unknown): SessionEndReason | null {
  if (!(error instanceof ApiClientError)) return null;
  if (error.status === 403 && error.code === 'ACCOUNT_DISABLED') return 'DISABLED';
  return error.status === 401 ? 'EXPIRED' : null;
}

function fetchResponse(path: string, options: RequestInit): Promise<Response> {
  return fetch(`${API_BASE_URL}${path}`, options).catch(error => {
    throw error instanceof TypeError ? new Error('Không thể kết nối. Vui lòng thử lại.') : error;
  });
}

export async function refreshAuthSession(): Promise<AuthTokenResponse> {
  const remainingSeconds = Math.ceil((refreshBlockedUntil - Date.now()) / 1000);
  if (remainingSeconds > 0) {
    throw new ApiClientError(429, {
      code: 'AUTH_RATE_LIMITED',
      message: 'Bạn thao tác quá nhanh. Vui lòng thử lại sau.',
      requestId: '',
      timestamp: new Date().toISOString(),
    }, String(remainingSeconds));
  }
  if (!activeRefreshPromise) {
    const startGeneration = authGeneration;
    activeRefreshPromise = (async () => {
      try {
        const response = await fetchResponse('/api/v1/auth/refresh', {
          method: 'POST',
          credentials: 'include',
          headers: {
            Accept: 'application/json',
          },
        });
        if (!response.ok) {
          const envelope = await response.json().catch(() => null) as Partial<ErrorEnvelope> | null;
          const error = new ApiClientError(response.status, envelope?.error ?? {
            code: response.status === 401 ? 'REFRESH_TOKEN_REVOKED' : 'INTERNAL_SERVER_ERROR',
            message: response.status === 401
              ? 'Phiên đăng nhập đã hết hạn hoặc bị thu hồi'
              : 'Không thể làm mới phiên lúc này. Vui lòng thử lại.',
            requestId: '',
            timestamp: new Date().toISOString(),
          }, response.headers.get('Retry-After'));
          if (response.status === 429 && startGeneration === authGeneration) {
            refreshBlockedUntil = Date.now() + (error.retryAfterSeconds || 5) * 1000;
          }
          throw error;
        }
        const { data } = await response.json() as ApiResponse<AuthTokenResponse>;
        if (startGeneration !== authGeneration || !data?.accessToken) {
          throw new Error('Không thể làm mới phiên lúc này. Vui lòng thử lại.');
        }
        inMemoryAccessToken = data.accessToken;
        return data;
      } finally {
        activeRefreshPromise = null;
      }
    })();
  }
  return activeRefreshPromise;
}

export interface RequestOptions extends Omit<RequestInit, 'body'> {
  body?: unknown;
  skipAuthRefresh?: boolean;
}

async function rawRequest<T>(path: string, options: RequestOptions = {}, responseType: 'json' | 'blob' = 'json'): Promise<T> {
  const { body, headers: customHeaders, skipAuthRefresh, ...rest } = options;

  const headers = new Headers(customHeaders);
  if (!headers.has('Accept')) {
    headers.set('Accept', 'application/json');
  }

  const isFormData = typeof FormData !== 'undefined' && body instanceof FormData;
  if (body !== undefined && !isFormData && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const sentToken = inMemoryAccessToken;
  const sentGeneration = authGeneration;
  if (sentToken && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${sentToken}`);
  } else if (devActorHeader) {
    headers.set('X-Actor-Id', devActorHeader.userId);
    headers.set('X-Actor-Role', devActorHeader.role);
    if (devActorHeader.email) {
      headers.set('X-Actor-Email', devActorHeader.email);
    }
    if (devActorHeader.enabled !== undefined) {
      headers.set('X-Actor-Enabled', String(devActorHeader.enabled));
    }
  }

  const serializedBody: BodyInit | undefined =
    body === undefined
      ? undefined
      : isFormData
      ? (body as FormData)
      : JSON.stringify(body);

  const executeFetch = () =>
    fetchResponse(path, {
      ...rest,
      headers,
      body: serializedBody,
      credentials: 'include',
    });

  let response = await executeFetch();

  let refreshFailure: SessionEndReason | null = null;
  const refreshable = !skipAuthRefresh && !path.startsWith('/api/v1/auth/');
  if (response.status === 401 && refreshable && sentGeneration === authGeneration) {
    let refreshedToken = inMemoryAccessToken !== sentToken ? inMemoryAccessToken : null;
    if (!refreshedToken) {
      try {
        refreshedToken = (await refreshAuthSession()).accessToken;
      } catch (error) {
        refreshFailure = refreshEndReason(error);
        // A temporary refresh failure should surface as an operation error and allow a retry.
        if (!refreshFailure) throw error;
      }
    }
    if (refreshedToken && sentGeneration === authGeneration) {
      headers.set('Authorization', `Bearer ${refreshedToken}`);
      response = await executeFetch();
    }
  }

  if (response.status === 204) {
    return undefined as T;
  }
  if (response.ok && responseType === 'blob') return await response.blob() as T;

  const text = await response.text();
  let parsed: unknown = null;
  if (text) {
    try {
      parsed = JSON.parse(text);
    } catch {
      parsed = null;
    }
  }

  if (!response.ok) {
    const envelope = parsed as Partial<ErrorEnvelope> | null;
    const reason: SessionEndReason | null = envelope?.error?.code === 'ACCOUNT_DISABLED'
      ? 'DISABLED' : refreshFailure;
    // Only a request sent while signed in ends the session, and only the first one of a burst.
    if (reason && sentToken && sentGeneration === authGeneration) {
      setAccessToken(null);
      sessionEndedHandler?.(reason);
    }
    if (envelope?.error && envelope.error.code) {
      throw new ApiClientError(response.status, envelope.error, response.headers.get("Retry-After"));
    }
    const fallbackByStatus: Record<number, string> = {
      400: 'Dữ liệu gửi lên không hợp lệ. Vui lòng kiểm tra lại.',
      401: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
      403: 'Bạn không có quyền thực hiện thao tác này.',
      404: 'Không tìm thấy dữ liệu yêu cầu.',
      409: 'Dữ liệu đã thay đổi hoặc bị trùng. Vui lòng tải lại và thử lại.',
      413: 'Tệp tải lên vượt quá dung lượng cho phép.',
      429: 'Bạn thao tác quá nhanh. Vui lòng đợi vài giây rồi thử lại.',
    };
    const fallbackMessage =
      fallbackByStatus[response.status] ||
      (response.status >= 500
        ? 'Hệ thống đang gặp sự cố tạm thời. Vui lòng thử lại sau.'
        : 'Không thể hoàn tất yêu cầu. Vui lòng thử lại.');
    throw new ApiClientError(response.status, {
      code:
        response.status === 401
          ? 'UNAUTHORIZED'
          : response.status === 403
            ? 'FORBIDDEN'
            : response.status === 404
              ? 'RESOURCE_NOT_FOUND'
              : response.status === 409
                ? 'CONFLICT'
                : 'INTERNAL_SERVER_ERROR',
      message: fallbackMessage,
      requestId: response.headers.get('X-Request-Id') || '',
      timestamp: new Date().toISOString(),
    }, response.headers.get('Retry-After'));
  }

  return parsed as T;
}

/**
 * Helper to unwrap `ApiResponse<T>` (`{ data: T }`) returned by Backend controllers.
 */
export const apiClient = {
  async download(path: string): Promise<Blob> {
    return rawRequest<Blob>(path, { method: 'GET', headers: { Accept: 'application/octet-stream, application/json' } }, 'blob');
  },

  async get<T>(path: string, options?: RequestOptions): Promise<T> {
    const res = await rawRequest<ApiResponse<T>>(path, { ...options, method: 'GET' });
    return res.data;
  },

  async getPage<T>(path: string, options?: RequestOptions): Promise<PageResponse<T>> {
    return rawRequest<PageResponse<T>>(path, { ...options, method: 'GET' });
  },

  async getCursorPage<T>(path: string, options?: RequestOptions): Promise<CursorPageResponse<T>> {
    return rawRequest<CursorPageResponse<T>>(path, { ...options, method: 'GET' });
  },

  async post<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    const res = await rawRequest<ApiResponse<T>>(path, { ...options, method: 'POST', body });
    return res?.data;
  },

  async put<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    const res = await rawRequest<ApiResponse<T>>(path, { ...options, method: 'PUT', body });
    return res?.data;
  },

  async patch<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    const res = await rawRequest<ApiResponse<T>>(path, { ...options, method: 'PATCH', body });
    return res?.data;
  },

  async delete<T = void>(path: string, options?: RequestOptions): Promise<T> {
    const res = await rawRequest<ApiResponse<T>>(path, { ...options, method: 'DELETE' });
    return res?.data;
  },
};
