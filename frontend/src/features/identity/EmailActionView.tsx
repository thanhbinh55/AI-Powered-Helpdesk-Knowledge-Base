import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import {
  AlertCircle,
  ArrowLeft,
  Check,
  CheckCircle2,
  KeyRound,
  Loader2,
  Mail,
  MailCheck,
  Pencil,
} from 'lucide-react';
import { PasswordVisibilityButton } from '../../components/common/PasswordVisibilityButton';
import { vietnameseValidation } from '../../lib/vietnameseValidation';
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

interface ModeCopy {
  kicker: string;
  title: string;
  subtitle: string;
  stubHeading: string;
  stubDescription: string;
  stubTip: string;
  steps: readonly [string, string, string];
  passwordLabel?: string;
  passwordPlaceholder?: string;
  confirmPlaceholder?: string;
}

const MODE_COPY: Record<EmailAction['mode'], ModeCopy> = {
  'resend-verification': {
    kicker: 'XÁC MINH EMAIL',
    title: 'Kiểm tra hộp thư',
    subtitle: 'Mở liên kết trong email để tạo mật khẩu và hoàn tất đăng ký.',
    stubHeading: 'Xác minh email để mở tài khoản.',
    stubDescription: 'Xác minh email giúp đảm bảo phiếu hỗ trợ và phản hồi luôn gửi đúng hộp thư của bạn.',
    stubTip: 'Mẹo: Kiểm tra thêm mục Thư rác (Spam) hoặc Quảng cáo nếu chưa thấy thư từ Clarune.',
    steps: ['Nhập thông tin đăng ký', 'Mở liên kết trong hộp thư', 'Tạo mật khẩu & đăng nhập'],
  },
  'verify-email': {
    kicker: 'HOÀN TẤT ĐĂNG KÝ',
    title: 'Hoàn tất đăng ký',
    subtitle: 'Tạo mật khẩu cho tài khoản Clarune của bạn để bắt đầu gửi và theo dõi phiếu hỗ trợ.',
    stubHeading: 'Bước cuối để kích hoạt tài khoản.',
    stubDescription: 'Khi bạn lưu mật khẩu, Clarune sẽ kiểm tra liên kết để xác minh email và kích hoạt tài khoản.',
    stubTip: `Chọn mật khẩu riêng cho Clarune. ${passwordHint}. Có thể dùng cụm mật khẩu dễ nhớ.`,
    steps: ['Nhập thông tin đăng ký', 'Mở liên kết trong hộp thư', 'Tạo mật khẩu & đăng nhập'],
    passwordLabel: 'Mật khẩu',
    passwordPlaceholder: `Nhập mật khẩu (${passwordHint.toLowerCase()})`,
    confirmPlaceholder: 'Nhập lại mật khẩu vừa tạo',
  },
  'forgot-password': {
    kicker: 'KHÔI PHỤC TÀI KHOẢN',
    title: 'Quên mật khẩu',
    subtitle: 'Nhập email đã đăng ký tài khoản Clarune. Chúng tôi sẽ gửi liên kết đặt lại mật khẩu vào hộp thư.',
    stubHeading: 'Khôi phục quyền truy cập nhanh chóng.',
    stubDescription: 'Nhập địa chỉ email tài khoản để nhận liên kết đặt lại mật khẩu dùng một lần.',
    stubTip: 'Liên kết có thời hạn ngắn để bảo vệ tài khoản của bạn.',
    steps: ['Nhập email tài khoản', 'Mở liên kết trong hộp thư', 'Đặt mật khẩu mới'],
  },
  'reset-password': {
    kicker: 'ĐẶT LẠI MẬT KHẨU',
    title: 'Đặt lại mật khẩu',
    subtitle: 'Tạo mật khẩu mới cho tài khoản Clarune của bạn. Các phiên đăng nhập cũ sẽ cần đăng nhập lại.',
    stubHeading: 'Cập nhật mật khẩu bảo vệ tài khoản.',
    stubDescription: 'Chọn mật khẩu mới chưa từng sử dụng trước đây để tiếp tục sử dụng Clarune.',
    stubTip: `${passwordHint}. Có thể dùng cụm mật khẩu dễ nhớ.`,
    steps: ['Nhập email tài khoản', 'Mở liên kết trong hộp thư', 'Đặt mật khẩu mới'],
    passwordLabel: 'Mật khẩu mới',
    passwordPlaceholder: `Nhập mật khẩu mới (${passwordHint.toLowerCase()})`,
    confirmPlaceholder: 'Nhập lại mật khẩu mới',
  },
};

/**
 * Clarune v3 email-verification, password-setup, and account-recovery flows.
 */
export function EmailActionView({ action, onLogin, onEditEmail }: {
  action: EmailAction;
  onLogin: () => void;
  onEditEmail?: () => void;
}) {
  const [email, setEmail] = useState('email' in action ? action.email ?? '' : '');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmation, setShowConfirmation] = useState(false);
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
        setShowPassword(false);
        setShowConfirmation(false);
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

  const config = MODE_COPY[action.mode];
  const activeStep = 'token' in action
    ? (complete ? 3 : 2)
    : action.mode === 'resend-verification'
      ? 1
      : (notice ? 1 : 0);
  const passwordValid = password.length > 0 && !passwordProblem(password);
  const TipIcon = action.mode === 'resend-verification' ? MailCheck : 'token' in action ? KeyRound : Mail;
  const editableInputClass = 'w-full h-11 px-3 bg-white border border-[#7585b2] rounded-[6px] text-base sm:text-[14px] text-[#161a24] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8] focus:ring-2 focus:ring-[#1d3fa8]/20 aria-[invalid=true]:border-[#c8102e]';
  const passwordInputClass = 'w-full h-11 pl-3 pr-11 bg-white border border-[#7585b2] rounded-[6px] text-base sm:text-[14px] text-[#161a24] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8] focus:ring-2 focus:ring-[#1d3fa8]/20 aria-[invalid=true]:border-[#c8102e]';

  return (
    <main className="min-h-dvh bg-[#1d3fa8] flex flex-col items-center justify-center p-4 sm:p-10 relative overflow-hidden">
      <p
        aria-hidden="true"
        className="hidden lg:block pointer-events-none select-none absolute right-[-20px] top-[-60px] font-clarune-condensed font-bold text-[200px] leading-[0.9] tracking-[-4px] text-transparent"
        style={{ WebkitTextStroke: '1.5px rgba(201, 212, 245, 0.25)' }}
      >
        HD-0001
      </p>

      <div className="relative w-full max-w-[960px] my-4">
        <div
          aria-hidden="true"
          className="hidden md:block absolute inset-0 bg-[#fff4db] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] rotate-[0.8deg] translate-y-3"
        />
        <div
          aria-hidden="true"
          className="hidden md:block absolute inset-0 bg-[#fce9ec] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] -rotate-[0.8deg] translate-y-2"
        />

        <section className="relative z-10 bg-[#fff9ec] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] flex flex-col md:flex-row overflow-hidden min-h-[560px]">
          {/* Left Blue Stub */}
          <div className="bg-[#3557c4] md:w-[390px] shrink-0 px-6 py-5 md:p-10 flex flex-col justify-between gap-4 md:gap-8 border-b-2 md:border-b-0 md:border-r-2 border-dashed border-[#afbde3] text-white relative">
            <span aria-hidden="true" className="hidden md:block absolute -right-[10px] -top-[10px] w-5 h-5 rounded-full bg-[#1d3fa8]" />
            <span aria-hidden="true" className="hidden md:block absolute -right-[10px] -bottom-[10px] w-5 h-5 rounded-full bg-[#1d3fa8]" />

            <div className="space-y-1.5 md:space-y-3">
              <div className="flex items-center gap-2">
                <img
                  src={`${import.meta.env.BASE_URL}brand/clarune-mark.svg`}
                  alt="Clarune"
                  className="w-5 h-5 md:w-6 md:h-6 brightness-0 invert"
                />
                <span className="font-semibold text-[18px] md:text-[20px] leading-[24px] md:leading-[28px]">Clarune</span>
              </div>
              <h2 className="font-clarune-condensed font-bold text-[22px] leading-[28px] md:text-[34px] md:leading-[40px] text-balance">
                {config.stubHeading}
              </h2>
              <p className="hidden md:block text-[14px] leading-[22px] text-[#e8eeff] text-pretty">
                {complete ? 'Bạn có thể đăng nhập bằng mật khẩu vừa lưu.' : config.stubDescription}
              </p>
            </div>

            <ol className="hidden md:block space-y-3.5">
              {config.steps.map((label, index) => {
                const done = index < activeStep;
                const current = index === activeStep;
                return (
                  <li key={label} className="flex items-center gap-3">
                    {done ? (
                      <span
                        aria-hidden="true"
                        className="size-6 shrink-0 rounded-full bg-[#1e7a4c] border-2 border-white flex items-center justify-center text-white"
                      >
                        <Check className="size-3.5" strokeWidth={3} />
                      </span>
                    ) : current ? (
                      <span
                        aria-hidden="true"
                        className="size-6 shrink-0 rounded-full bg-white text-[#1d3fa8] font-bold text-[12px] tabular-nums flex items-center justify-center"
                      >
                        {index + 1}
                      </span>
                    ) : (
                      <span
                        aria-hidden="true"
                        className="size-6 shrink-0 rounded-full border-2 border-white/60 text-white font-semibold text-[12px] tabular-nums flex items-center justify-center"
                      >
                        {index + 1}
                      </span>
                    )}
                    <span className={`text-[14px] ${current || done ? 'font-semibold text-white' : 'text-[#e8eeff]'}`}>
                      {label}
                    </span>
                  </li>
                );
              })}
            </ol>

            <div className="hidden md:flex items-start gap-2.5 rounded-[6px] bg-[#2b4ab0] border border-[#5f7ee0] p-3.5 text-[13px] leading-[20px] text-white">
              <TipIcon aria-hidden="true" className="size-4 shrink-0 mt-0.5 text-[#e8eeff]" />
              <p className="text-pretty">{config.stubTip}</p>
            </div>
          </div>

          {/* Right Cream Form */}
          <div className="flex-1 px-6 sm:px-14 py-8 md:py-10 flex flex-col justify-start">
            <div className="border-b border-[#d5ddf0] pb-3 mb-6 flex items-center justify-between gap-2">
              <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#7a5c45]">
                {config.kicker}
              </p>
              {!complete && (
                <span className="md:hidden text-[12px] font-semibold text-[#1d3fa8] tabular-nums">
                  Bước {Math.min(activeStep + 1, config.steps.length)}/{config.steps.length}
                </span>
              )}
            </div>

            <h1 className="font-clarune-condensed font-bold text-[34px] sm:text-[36px] leading-[42px] text-[#161a24] text-balance">
              {config.title}
            </h1>
            {!complete && (
              <p className="text-[14px] leading-[22px] text-[#4f5a73] mt-1.5 mb-5 text-pretty">
                {config.subtitle}
              </p>
            )}

            {notice && (
              complete ? (
                <div
                  role="status"
                  className="mt-5 mb-5 p-4 rounded-[6px] bg-[#eaf7f0] border border-[#9fd4b7] text-[#145936] text-[14px] leading-[22px] flex items-start gap-2.5"
                >
                  <CheckCircle2 aria-hidden="true" className="size-5 shrink-0 mt-0.5 text-[#1e7a4c]" />
                  <p className="text-pretty font-medium">{notice}</p>
                </div>
              ) : (
                <div
                  role="status"
                  className="mb-5 p-3.5 rounded-[6px] bg-[#eef2fb] border border-[#afbde3] text-[#161a24] text-[13px] leading-[20px] flex items-start gap-2.5"
                >
                  <Mail aria-hidden="true" className="size-4 shrink-0 mt-0.5 text-[#1d3fa8]" />
                  <p className="text-pretty">{notice}</p>
                </div>
              )
            )}

            {error && (
              <div
                role="alert"
                className="mb-4 p-3 rounded-[6px] bg-[#fce9ec] border border-[#f5c2ca] text-[#9e1028] text-[13px] flex items-start gap-2"
              >
                <AlertCircle aria-hidden="true" className="size-4 shrink-0 mt-0.5" />
                <span>{error}</span>
              </div>
            )}

            {!complete && (
              <form {...vietnameseValidation} onSubmit={submit} className="space-y-4">
                {'token' in action ? (
                  <>
                    <div className="space-y-1.5">
                      <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="email-action-password">
                        {config.passwordLabel}
                      </label>
                      <div className="relative">
                        <input
                          id="email-action-password"
                          type={showPassword ? 'text' : 'password'}
                          autoComplete="new-password"
                          required
                          className={passwordInputClass}
                          value={password}
                          placeholder={config.passwordPlaceholder}
                          aria-invalid={Boolean(errors.password)}
                          aria-describedby={errors.password ? 'email-action-password-error' : 'email-action-password-help'}
                          onChange={(event) => {
                            setPassword(event.target.value);
                            setErrors(prev => ({ ...prev, password: undefined }));
                            setError('');
                          }}
                        />
                        <PasswordVisibilityButton visible={showPassword} onToggle={() => setShowPassword(v => !v)} />
                      </div>
                      <p
                        id="email-action-password-help"
                        className={`text-[13px] flex items-center gap-1.5 ${passwordValid ? 'text-[#1e7a4c] font-medium' : 'text-[#4f5a73]'}`}
                      >
                        {passwordValid && <Check aria-hidden="true" className="size-3.5 shrink-0" />}
                        <span>{passwordHint}. Có thể dùng cụm mật khẩu.</span>
                      </p>
                      {errors.password && (
                        <p id="email-action-password-error" role="alert" className="text-[13px] text-[#9e1028]">
                          {errors.password}
                        </p>
                      )}
                    </div>

                    <div className="space-y-1.5">
                      <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="email-action-confirm">
                        Nhập lại mật khẩu
                      </label>
                      <div className="relative">
                        <input
                          id="email-action-confirm"
                          type={showConfirmation ? 'text' : 'password'}
                          autoComplete="new-password"
                          required
                          className={passwordInputClass}
                          value={confirmation}
                          placeholder={config.confirmPlaceholder}
                          aria-invalid={Boolean(errors.confirmPassword)}
                          aria-describedby={errors.confirmPassword ? 'email-action-confirm-error' : undefined}
                          onChange={(event) => {
                            setConfirmation(event.target.value);
                            setErrors(prev => ({ ...prev, confirmPassword: undefined }));
                            setError('');
                          }}
                        />
                        <PasswordVisibilityButton
                          visible={showConfirmation}
                          onToggle={() => setShowConfirmation(v => !v)}
                          showLabel="Hiện mật khẩu nhập lại"
                          hideLabel="Ẩn mật khẩu nhập lại"
                        />
                      </div>
                      {!errors.confirmPassword && confirmation.length > 0 && (
                        <p className={`text-[13px] ${password === confirmation ? 'text-[#1e7a4c] font-medium' : 'text-[#9e1028]'}`}>
                          {password === confirmation ? 'Mật khẩu khớp.' : 'Hai mật khẩu chưa khớp.'}
                        </p>
                      )}
                      {errors.confirmPassword && (
                        <p id="email-action-confirm-error" role="alert" className="text-[13px] text-[#9e1028]">
                          {errors.confirmPassword}
                        </p>
                      )}
                    </div>
                  </>
                ) : (
                  <div className="space-y-1.5">
                    <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="email-action-email">
                      Email
                    </label>
                    {onEditEmail ? (
                      <div className="relative">
                        <Mail
                          aria-hidden="true"
                          className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 size-4 text-[#4f5a73]"
                        />
                        <input
                          id="email-action-email"
                          type="email"
                          autoComplete="email"
                          required
                          readOnly
                          className="w-full h-11 pl-9 pr-3 bg-[#f3efe4] border border-[#d5ddf0] rounded-[6px] text-base sm:text-[14px] text-[#161a24] font-medium cursor-default focus:outline-none aria-[invalid=true]:border-[#c8102e]"
                          value={email}
                          aria-invalid={Boolean(errors.email)}
                          aria-describedby={errors.email ? 'email-action-email-error' : undefined}
                          onChange={(event) => {
                            setEmail(event.target.value);
                            setErrors(prev => ({ ...prev, email: undefined }));
                            setError('');
                          }}
                        />
                      </div>
                    ) : (
                      <input
                        id="email-action-email"
                        type="email"
                        autoComplete="email"
                        required
                        className={editableInputClass}
                        value={email}
                        placeholder="khachhang.mau@vidu.vn"
                        aria-invalid={Boolean(errors.email)}
                        aria-describedby={errors.email ? 'email-action-email-error' : undefined}
                        onChange={(event) => {
                          setEmail(event.target.value);
                          setErrors(prev => ({ ...prev, email: undefined }));
                          setError('');
                        }}
                      />
                    )}
                    {errors.email && (
                      <p id="email-action-email-error" role="alert" className="text-[13px] text-[#9e1028]">
                        {errors.email}
                      </p>
                    )}
                  </div>
                )}

                <button
                  type="submit"
                  disabled={busy || secondsLeft > 0}
                  className="w-full h-11 rounded-[6px] font-semibold text-[14px] transition flex items-center justify-center gap-2 tabular-nums bg-[#1d3fa8] hover:bg-[#16338a] text-white disabled:bg-[#e7ecf7] disabled:text-[#4f5a73] disabled:border disabled:border-[#d5ddf0] disabled:cursor-not-allowed"
                >
                  {busy && <Loader2 aria-hidden="true" className="size-4 animate-spin" />}
                  {busy
                    ? 'Đang xử lý…'
                    : 'token' in action
                      ? 'Lưu mật khẩu'
                      : action.mode === 'resend-verification'
                        ? `Gửi lại liên kết${secondsLeft > 0 ? ` (${secondsLeft}s)` : ''}`
                        : 'Gửi liên kết'}
                </button>

                {action.mode === 'resend-verification' && secondsLeft > 0 && !busy && (
                  <p className="text-[12px] text-[#4f5a73] text-center text-pretty">
                    Có thể gửi lại email sau khi hết đếm ngược hoặc sửa lại địa chỉ email bên dưới.
                  </p>
                )}
              </form>
            )}

            {onEditEmail && !complete && (
              <button
                type="button"
                onClick={onEditEmail}
                disabled={busy}
                className="mt-3 w-full h-11 rounded-[6px] border border-[#7585b2] bg-white hover:bg-[#eef2fb] disabled:opacity-60 text-[#1d3fa8] font-semibold text-[14px] transition flex items-center justify-center gap-2"
              >
                <Pencil aria-hidden="true" className="size-4" />
                <span>Sửa email</span>
              </button>
            )}

            {complete ? (
              <button
                type="button"
                onClick={onLogin}
                className="w-full h-11 rounded-[6px] bg-[#1d3fa8] hover:bg-[#16338a] text-white font-semibold text-[14px] transition flex items-center justify-center"
              >
                Về trang đăng nhập
              </button>
            ) : (
              <div className="mt-5 pt-4 border-t border-[#d5ddf0]">
                <button
                  type="button"
                  onClick={onLogin}
                  className="inline-flex items-center gap-1.5 min-h-11 text-[14px] font-semibold text-[#1d3fa8] hover:text-[#16338a]"
                >
                  <ArrowLeft aria-hidden="true" className="size-4" />
                  <span>Về trang đăng nhập</span>
                </button>
              </div>
            )}
          </div>
        </section>
      </div>

      <p className="text-[13px] text-[#c9d4f5] text-center mt-4 md:mt-14">
        Dành cho khách hàng và nhân viên chăm sóc khách hàng của chuỗi điện máy Clarune
      </p>
    </main>
  );
}
