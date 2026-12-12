import { authErrorMessage } from './authForm';
import React, { useRef, useState } from 'react';
import { AlertCircle, Loader2 } from 'lucide-react';
import { vietnameseValidation } from '../../lib/vietnameseValidation';
import { PasswordVisibilityButton } from '../../components/common/PasswordVisibilityButton';
import { ApiClientError, identityApi } from '../../services';
import { UserProfileDto } from '../../types/api';
import { formatClock } from '../../lib/formatTime';

interface LoginViewProps {
  onLoginSuccess: (user: UserProfileDto) => void;
  onForgotPassword: () => void;
  onNavigateRegister: () => void;
  passwordChangedEmail?: string;
  /** Why the previous session ended, shown until the next attempt. */
  notice?: string;
}

const BARCODE_WIDTHS = [3, 1, 2, 1, 4, 1, 2, 1, 1, 3, 1, 2, 4, 1, 2, 1, 3, 1, 2, 1, 1, 3, 2, 1];

/**
 * Figma ver3 Screen I01 (Desktop) / I05 (Mobile) — Đăng nhập hệ thống.
 */
export const LoginView: React.FC<LoginViewProps> = ({
  onLoginSuccess,
  onNavigateRegister,
  onForgotPassword,
  passwordChangedEmail = '',
  notice,
}) => {
  const [email, setEmail] = useState(passwordChangedEmail);
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(notice ?? null);
  const [lockNotice, setLockNotice] = useState<{ message: string; unlockMessage: string } | null>(null);
  const emailRevision = useRef(0);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setLockNotice(null);

    if (!email.trim() || !password) {
      setErrorMsg('Vui lòng nhập đầy đủ email và mật khẩu.');
      return;
    }

    setLoading(true);
    const revision = emailRevision.current;
    try {
      const res = await identityApi.login({
        email: email.trim(),
        password,
      });
      onLoginSuccess(res.user);
    } catch (err) {
      if (err instanceof ApiClientError) {
        if (err.code === 'ACCOUNT_LOCKED') {
          if (revision !== emailRevision.current) return;
          const until = err.details?.lockedUntil;
          const timestamp = typeof until === 'string' ? Date.parse(until) : NaN;
          const minutes = Math.ceil((timestamp - Date.now()) / 60_000);
          const unlockMessage = typeof until !== 'string' || !Number.isFinite(timestamp)
            ? 'Vui lòng thử lại sau ít phút.'
            : minutes > 0 ? `Mở khóa lúc ${formatClock(until)} (còn\u00a0${minutes}\u00a0phút).`
              : 'Bạn có thể thử đăng nhập lại ngay.';
          setLockNotice({ message: err.message, unlockMessage });
        } else if (err.code === 'ACCOUNT_DISABLED') {
          setErrorMsg('Tài khoản đã bị vô hiệu hóa. Vui lòng liên hệ Quản trị viên.');
        } else if (err.status === 429) {
          setErrorMsg(authErrorMessage(err));
        } else if (err.status === 401) {
          setErrorMsg('Email hoặc mật khẩu không chính xác.');
        } else {
          setErrorMsg(err.message);
        }
      } else {
        setErrorMsg('Không thể kết nối đến máy chủ. Vui lòng thử lại sau.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="min-h-screen bg-[#1d3fa8] flex flex-col items-center justify-center p-4 sm:p-10 relative overflow-hidden">
      {/* Watermark Hero Text (Figma I01) */}
      <p
        aria-hidden
        className="hidden lg:block pointer-events-none select-none absolute right-[-20px] top-[-60px] font-clarune-condensed font-bold text-[200px] leading-[0.9] tracking-[-4px] text-transparent"
        style={{ WebkitTextStroke: '1.5px rgba(201, 212, 245, 0.25)' }}
      >
        HD-0001
      </p>

      {/* Ticket Stack Container */}
      <div className="relative w-full max-w-[960px] my-4">
        {/* Tờ vàng lót sau */}
        <div
          aria-hidden
          className="hidden md:block absolute inset-0 bg-[#fff4db] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] rotate-[0.8deg] translate-y-3"
        />

        {/* Tờ hồng lót sau */}
        <div
          aria-hidden
          className="hidden md:block absolute inset-0 bg-[#fce9ec] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] -rotate-[0.8deg] translate-y-2"
        />

        {/* Red Stamp "ĐANG XỬ LÝ" */}
        <div
          aria-hidden
          className="hidden sm:flex absolute -top-4 right-5 z-20 rotate-6 border-2 border-[#c8102e] bg-[#fff9ec]/90 px-4 py-1.5 rounded-[4px] pointer-events-none"
        >
          <span className="font-clarune-condensed font-bold text-[28px] leading-[34px] uppercase text-[#c8102e] tracking-wide">
            Đang xử lý
          </span>
        </div>

        {/* Main Card: Phiếu đăng nhập */}
        <div className="relative z-10 bg-[#fff9ec] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] flex flex-col md:flex-row overflow-hidden min-h-[560px]">
          {/* Left Stub (Cuống phiếu) — compact strip on mobile (#27) */}
          <div className="bg-[#3557c4] md:w-[390px] shrink-0 px-6 py-4 md:p-10 flex flex-col justify-between gap-3 md:gap-8 border-b-2 md:border-b-0 md:border-r-2 border-dashed border-[#afbde3] text-white relative">
            {/* Stub Notches */}
            <span className="hidden md:block absolute -right-[10px] -top-[10px] w-5 h-5 rounded-full bg-[#1d3fa8]" />
            <span className="hidden md:block absolute -right-[10px] -bottom-[10px] w-5 h-5 rounded-full bg-[#1d3fa8]" />

            <div className="space-y-1.5 md:space-y-3">
              <div className="flex items-center gap-2">
                <img
                  src={`${import.meta.env.BASE_URL}brand/clarune-mark.svg`}
                  alt="Clarune"
                  className="w-5 h-5 md:w-6 md:h-6 brightness-0 invert"
                />
                <span className="font-semibold text-[18px] md:text-[20px] leading-[24px] md:leading-[28px]">Clarune</span>
              </div>
              <h2 className="font-clarune-condensed font-bold text-[22px] leading-[28px] md:text-[36px] md:leading-[42px]">
                Mỗi yêu cầu là một phiếu tiếp nhận.
              </h2>
              <p className="hidden md:block text-[14px] leading-[22px] text-[#e8eeff]">
                Có số phiếu, trạng thái và lịch sử xử lý, theo dõi từ lúc gửi đến khi xong.
              </p>
            </div>

            <div className="hidden md:block space-y-3">
              <div className="flex items-center gap-3">
                <span className="w-4 h-4 rounded-full bg-white border-2 border-white inline-block" />
                <span className="font-semibold text-[14px]">Đã tiếp nhận</span>
              </div>
              <div className="flex items-center gap-3">
                <span className="w-4 h-4 rounded-full bg-[#c8102e] border-2 border-white inline-block" />
                <span className="font-semibold text-[14px]">Đang xử lý</span>
              </div>
              <div className="flex items-center gap-3">
                <span className="w-4 h-4 rounded-full bg-[#1e7a4c] border-2 border-white inline-block" />
                <span className="font-semibold text-[14px]">Đã giải quyết</span>
              </div>
            </div>

            <div className="hidden md:block space-y-1.5 pt-2">
              <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[var(--nav-fg)]">
                PHIẾU MẪU
              </p>
              <p className="font-clarune-condensed font-bold text-[34px] leading-[40px]">HD-0001</p>
              <p className="text-[13px] text-[#e8eeff]">Tivi không lên nguồn · Khách hàng mẫu</p>
              <div className="flex items-start gap-[3px] pt-1" aria-hidden>
                {BARCODE_WIDTHS.map((w, idx) => (
                  <div key={idx} className="bg-white h-7" style={{ width: `${w}px` }} />
                ))}
              </div>
            </div>
          </div>

          {/* Right Form Area */}
          <div className="flex-1 px-6 sm:px-14 py-10 flex flex-col justify-center">
            <div className="border-b border-[#d5ddf0] pb-3 mb-6">
              <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#7a5c45]">
                PHIẾU ĐĂNG NHẬP
              </p>
            </div>

            <h1 className="font-clarune-condensed font-bold text-[36px] leading-[44px] text-[#161a24]">
              Đăng nhập
            </h1>
            <p className="text-[14px] text-[#4f5a73] mt-1 mb-5">
              Dùng email và mật khẩu đã đăng ký.
            </p>

            {passwordChangedEmail && (
              <div role="status" className="mb-4 p-3 rounded-[6px] bg-emerald-50 border border-emerald-200 text-emerald-800 text-[13px]">
                Đã đổi mật khẩu thành công. Vui lòng đăng nhập lại bằng mật khẩu mới.
              </div>
            )}

            {errorMsg && (
              <div role="alert" className="mb-4 p-3 rounded-[6px] bg-[#fce9ec] border border-[#f5c2ca] text-[#9e1028] text-[13px] flex items-start gap-2">
                <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                <span>{errorMsg}</span>
              </div>
            )}

            {lockNotice && (
              <div role="alert" className="mb-4 flex items-start gap-2 rounded-[6px] border border-current bg-[var(--status-warning-bg)] p-3 text-[13px] text-[var(--status-warning-fg)]">
                <AlertCircle aria-hidden="true" className="mt-0.5 h-4 w-4 shrink-0" />
                <div>
                  <p className="font-semibold">Tài khoản đang tạm khóa</p>
                  <p>{lockNotice.message}</p>
                  <p className="mt-1">{lockNotice.unlockMessage}</p>
                </div>
              </div>
            )}

            <form {...vietnameseValidation} onSubmit={handleSubmit} className="space-y-4">
              <div className="space-y-1.5">
                <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="login-email">
                  Email
                </label>
                <input
                  id="login-email"
                  type="email"
                  autoComplete="email"
                  required
                  value={email}
                  onChange={(e) => { emailRevision.current++; setEmail(e.target.value); setLockNotice(null); }}
                  placeholder="khachhang.mau@vidu.vn"
                  className="w-full h-[44px] px-3 bg-white border border-[#7585b2] rounded-[6px] text-base sm:text-[14px] text-[#161a24] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                />
              </div>

              <div className="space-y-1.5">
                <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="login-password">
                  Mật khẩu
                </label>
                <div className="relative">
                  <input
                    id="login-password"
                    type={showPassword ? 'text' : 'password'}
                    autoComplete="current-password"
                    required
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Nhập mật khẩu"
                    className="w-full h-[44px] pl-3 pr-11 bg-white border border-[#7585b2] rounded-[6px] text-base sm:text-[14px] text-[#161a24] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                  />
                  <PasswordVisibilityButton visible={showPassword} onToggle={() => setShowPassword(prev => !prev)} />
                </div>
              </div>

              <button
                type="submit"
                disabled={loading}
                aria-label={loading ? 'Đang xử lý…' : undefined}
                className="w-full h-[44px] bg-[#1d3fa8] hover:bg-[#16338a] disabled:opacity-60 text-white font-semibold text-[14px] rounded-[6px] transition flex items-center justify-center gap-2"
              >
                {loading && <Loader2 aria-hidden="true" className="w-4 h-4 animate-spin" />}
                <span role={loading ? 'status' : undefined}>{loading ? 'Đang xử lý…' : 'Đăng nhập'}</span>
              </button>
            </form>

            <button type="button" onClick={onForgotPassword} className="mt-3 min-h-11 text-sm font-semibold text-[#1d3fa8]">
              Quên mật khẩu?
            </button>
            <div className="mt-5 flex items-center gap-1.5 text-[14px]">
              <span className="text-[#4f5a73]">Chưa có tài khoản?</span>
              <button
                type="button"
                onClick={onNavigateRegister}
                className="min-h-11 font-semibold text-[#1d3fa8] hover:text-[#16338a]"
              >
                Đăng ký
              </button>
            </div>
          </div>
        </div>
      </div>

      <p className="text-[13px] text-[#c9d4f5] text-center mt-4 md:mt-14">
        Dành cho khách hàng và nhân viên chăm sóc khách hàng của chuỗi điện máy Clarune
      </p>
    </main>
  );
};
