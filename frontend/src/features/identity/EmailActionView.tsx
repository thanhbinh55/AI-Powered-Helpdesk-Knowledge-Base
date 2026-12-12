import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { identityApi } from '../../services';
import { authErrorMessage, fieldErrors, passwordHint, passwordProblem } from './authForm';

type LinkMode = 'verify-email' | 'reset-password';
export type EmailAction =
  | { mode: LinkMode; token: string }
  | { mode: 'forgot-password'; email?: string }
  | { mode: 'resend-verification'; email: string; retryAfterSeconds?: number };

function resendDeadline(now: number, seconds = 60) {
  return now + seconds * 1000;
}

export function readEmailAction(): EmailAction | null {
  const link = /^#(verify-email|reset-password)=([A-Za-z0-9_-]{43})$/.exec(window.location.hash);
  if (!link) return null;
  return { mode: link[1] as LinkMode, token: link[2] };
}

const titles = {
  'verify-email': 'Hoàn tất đăng ký',
  'reset-password': 'Đặt lại mật khẩu',
  'resend-verification': 'Kiểm tra hộp thư',
  'forgot-password': 'Quên mật khẩu',
};

export function EmailActionView({ action, onLogin, onEditEmail }: {
  action: EmailAction;
  onLogin: () => void;
  onEditEmail?: () => void;
}) {
  const [email, setEmail] = useState('email' in action ? action.email ?? '' : '');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [notice, setNotice] = useState(action.mode === 'resend-verification'
    ? 'Kiểm tra Hộp thư đến và Thư rác. Nếu chưa thấy thư, bạn có thể sửa email ngay hoặc gửi lại liên kết khi hết thời gian chờ.' : '');
  const [error, setError] = useState('');
  const [errors, setErrors] = useState<Partial<Record<'email' | 'password' | 'confirmPassword', string>>>({});
  const [busy, setBusy] = useState(false);
  const [complete, setComplete] = useState(false);
  const pending = useRef(false);
  const [now, setNow] = useState(Date.now);
  const [cooldownUntil, setCooldownUntil] = useState(() => action.mode === 'resend-verification'
    ? resendDeadline(now, action.retryAfterSeconds) : 0);
  const secondsLeft = Math.max(0, Math.ceil((cooldownUntil - now) / 1000));

  useEffect(() => {
    if (cooldownUntil <= Date.now()) {
      setNow(Date.now());
      return;
    }
    const timer = window.setInterval(() => {
      const time = Date.now();
      setNow(time);
      if (time >= cooldownUntil) window.clearInterval(timer);
    }, 250);
    return () => window.clearInterval(timer);
  }, [cooldownUntil]);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending.current || complete || (action.mode === 'resend-verification' && Date.now() < cooldownUntil)) return;
    setError('');
    setErrors({});
    setNotice('');
    if ('token' in action) {
      const problem = passwordProblem(password);
      if (problem || password !== confirmation) {
        setErrors(problem ? { password: problem } : { confirmPassword: 'Hai mật khẩu không khớp.' });
        return;
      }
    }
    pending.current = true;
    setBusy(true);
    try {
      if ('token' in action) {
        await identityApi.completeEmail(action.mode, action.token, password, confirmation);
        setPassword('');
        setConfirmation('');
        setComplete(true);
        setNotice(action.mode === 'verify-email' ? 'Tài khoản đã được xác minh. Bạn có thể đăng nhập.'
          : 'Mật khẩu đã được đặt lại. Vui lòng đăng nhập lại.');
      } else {
        const accepted = await identityApi.requestEmail(action.mode, email.trim());
        if (action.mode === 'resend-verification') {
          const time = Date.now();
          setNow(time);
          setCooldownUntil(resendDeadline(time, accepted?.retryAfterSeconds));
        }
        setNotice('Nếu địa chỉ đủ điều kiện, chúng tôi sẽ gửi liên kết vào hộp thư.');
      }
    } catch (failure) {
      const fields = fieldErrors(failure, ['email', 'password', 'confirmPassword'] as const);
      setErrors(fields);
      if (!Object.keys(fields).length) setError(authErrorMessage(failure));
    } finally {
      pending.current = false;
      setBusy(false);
    }
  }

  const inputClass = 'mt-1 block w-full rounded-md border border-[#7585b2] bg-white px-3 py-2';
  return <main className="grid min-h-screen place-items-center bg-[#1d3fa8] p-4">
    <section className="w-full max-w-md rounded-lg bg-[#fff9ec] p-6 text-[#161a24]">
      <h1 className="mb-4 text-2xl font-bold">{titles[action.mode]}</h1>
      {notice && <p role="status" className="mb-3">{notice}</p>}
      {error && <p role="alert" className="mb-3 text-[#9e1028]">{error}</p>}
      {!complete && <form onSubmit={submit} className="space-y-4">
        {'token' in action ? <>
          <label className="block">Mật khẩu mới
            <input type="password" autoComplete="new-password" required className={inputClass} value={password}
              aria-invalid={Boolean(errors.password)} aria-describedby={errors.password ? 'email-action-password-error' : 'email-action-password-help'}
              onChange={event => setPassword(event.target.value)} />
          </label>
          <p id="email-action-password-help" className="text-sm">{passwordHint}. Có thể dùng cụm mật khẩu.</p>
          {errors.password && <p id="email-action-password-error" role="alert" className="text-sm text-[#9e1028]">{errors.password}</p>}
          <label className="block">Nhập lại mật khẩu
            <input type="password" autoComplete="new-password" required className={inputClass} value={confirmation}
              aria-invalid={Boolean(errors.confirmPassword)} aria-describedby={errors.confirmPassword ? 'email-action-confirm-error' : undefined}
              onChange={event => setConfirmation(event.target.value)} />
          </label>
          {errors.confirmPassword && <p id="email-action-confirm-error" role="alert" className="text-sm text-[#9e1028]">{errors.confirmPassword}</p>}
        </> : <>
          <label className="block">Email
            <input type="email" autoComplete="email" required readOnly={Boolean(onEditEmail)} className={inputClass} value={email}
              aria-invalid={Boolean(errors.email)} aria-describedby={errors.email ? 'email-action-email-error' : undefined}
              onChange={event => setEmail(event.target.value)} />
          </label>
          {errors.email && <p id="email-action-email-error" role="alert" className="text-sm text-[#9e1028]">{errors.email}</p>}
        </>}
        <button type="submit" disabled={busy || secondsLeft > 0} className="rounded-md bg-[#1d3fa8] px-4 py-2 text-white disabled:opacity-60">
          {busy ? 'Đang xử lý…' : 'token' in action ? 'Lưu mật khẩu' : action.mode === 'resend-verification'
            ? `Gửi lại liên kết${secondsLeft > 0 ? ` (${secondsLeft}s)` : ''}`
            : 'Gửi liên kết'}
        </button>
      </form>}
      {onEditEmail && <button type="button" onClick={onEditEmail} disabled={busy}
        className="mt-4 mr-4 min-h-11 text-sm font-semibold text-[#1d3fa8]">Sửa email</button>}
      <button type="button" onClick={onLogin} className="mt-4 min-h-11 text-sm font-semibold text-[#1d3fa8]">Về trang đăng nhập</button>
    </section>
  </main>;
}
