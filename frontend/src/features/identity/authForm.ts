import { ApiClientError } from '../../lib/apiClient';

export function fieldErrors<K extends string>(error: unknown, fields: readonly K[]) {
  const result: Partial<Record<K, string>> = {};
  if (!(error instanceof ApiClientError) || error.code !== 'VALIDATION_FAILED') return result;
  for (const field of fields) {
    const message = error.details?.[field];
    if (typeof message === 'string' && message.length <= 240) result[field] = message;
  }
  return result;
}

export function authErrorMessage(error: unknown) {
  if (error instanceof ApiClientError) {
    if (error.status === 429) {
      if (error.details?.emailCheckBusy === true) {
        return `Dịch vụ kiểm tra email đang bận. Hãy thử lại sau ${error.retryAfterSeconds ?? 3} giây.`;
      }
      return error.retryAfterSeconds
        ? `Bạn thao tác quá nhanh. Hãy thử lại sau ${error.retryAfterSeconds} giây.`
        : 'Bạn thao tác quá nhanh. Vui lòng đợi rồi thử lại.';
    }
    if (error.status === 503) return 'Dịch vụ tài khoản đang tạm gián đoạn. Vui lòng thử lại sau.';
    if (error.status === 400 && error.code === 'INVALID_REQUEST') return 'Liên kết không hợp lệ hoặc đã hết hạn.';
  }
  return 'Không thể hoàn tất yêu cầu. Vui lòng thử lại.';
}

const minimumPasswordLength = 8;
export const passwordHint = `Tối thiểu ${minimumPasswordLength} ký tự`;

export function passwordProblem(value: string) {
  if (!value.trim()) return 'Mật khẩu không được để trống.';
  if ([...value].length < minimumPasswordLength) return `Mật khẩu phải có ít nhất ${minimumPasswordLength} ký tự.`;
  if (new TextEncoder().encode(value).length > 72) return 'Mật khẩu tối đa 72 byte UTF-8.';
  return '';
}
