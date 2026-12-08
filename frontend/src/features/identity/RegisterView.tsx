import React, { useState } from 'react';
import { Eye, EyeOff, AlertCircle, Loader2 } from 'lucide-react';
import { ApiClientError, identityApi } from '../../services';

interface RegisterViewProps {
  onRegisterSuccess: (email: string) => void;
  onNavigateLogin: () => void;
}

const BARCODE_WIDTHS = [3, 1, 2, 1, 4, 1, 2, 1, 1, 3, 1, 2, 4, 1, 2, 1, 3, 1, 2, 1, 1, 3, 2, 1];

/**
 * Figma ver3 Screen I02 — Đăng ký tài khoản Khách hàng (UC-01 Flow A).
 */
export const RegisterView: React.FC<RegisterViewProps> = ({
  onRegisterSuccess,
  onNavigateLogin,
}) => {
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);

    if (fullName.trim().length < 2) {
      setErrorMsg('Họ và tên phải có ít nhất 2 ký tự.');
      return;
    }
    if (password.length < 8) {
      setErrorMsg('Mật khẩu phải có ít nhất 8 ký tự.');
      return;
    }
    if (password !== confirmPassword) {
      setErrorMsg('Mật khẩu và xác nhận mật khẩu không khớp.');
      return;
    }

    setLoading(true);
    try {
      const created = await identityApi.register({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
        confirmPassword,
      });
      onRegisterSuccess(created.email);
    } catch (err) {
      if (err instanceof ApiClientError) {
        if (err.code === 'EMAIL_ALREADY_EXISTS') {
          setErrorMsg('Email này đã được đăng ký. Vui lòng dùng email khác hoặc đăng nhập.');
        } else {
          setErrorMsg(err.message);
        }
      } else {
        setErrorMsg('Không thể kết nối đến máy chủ để tạo tài khoản.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#1d3fa8] flex flex-col items-center justify-center p-4 sm:p-10 relative overflow-hidden">
      <p
        aria-hidden
        className="hidden lg:block pointer-events-none select-none absolute right-[-20px] top-[-60px] font-clarune-condensed font-bold text-[200px] leading-[0.9] tracking-[-4px] text-transparent"
        style={{ WebkitTextStroke: '1.5px rgba(201, 212, 245, 0.25)' }}
      >
        HD-0001
      </p>

      <div className="relative w-full max-w-[960px] my-4">
        <div
          aria-hidden
          className="hidden md:block absolute inset-0 bg-[#fff4db] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] rotate-[0.8deg] translate-y-6"
        >
          <span className="absolute right-6 bottom-1 font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#8a5a00]">
            LIÊN 3 · KHÁCH GIỮ
          </span>
        </div>

        <div
          aria-hidden
          className="hidden md:block absolute inset-0 bg-[#fce9ec] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] -rotate-[0.8deg] translate-y-5"
        >
          <span className="absolute left-7 bottom-1 font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#9e1028]">
            LIÊN 2 · LƯU NỘI BỘ
          </span>
        </div>

        <div
          aria-hidden
          className="hidden sm:flex absolute -top-4 right-5 z-20 rotate-6 border-2 border-[#c8102e] bg-[#fff9ec]/90 px-4 py-1.5 rounded-[4px] pointer-events-none"
        >
          <span className="font-clarune-condensed font-bold text-[28px] leading-[34px] uppercase text-[#c8102e] tracking-wide">
            Đang xử lý
          </span>
        </div>

        <div className="relative z-10 bg-[#fff9ec] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_24px_56px_rgba(22,26,36,0.48)] flex flex-col md:flex-row overflow-hidden min-h-[600px]">
          {/* Left Stub — compact strip on mobile (#27) */}
          <div className="bg-[#3557c4] md:w-[390px] shrink-0 px-6 py-4 md:p-10 flex flex-col justify-between gap-3 md:gap-8 border-b-2 md:border-b-0 md:border-r-2 border-dashed border-[#afbde3] text-white relative">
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
              <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#c9d4f5]">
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

          {/* Right Form */}
          <div className="flex-1 px-6 sm:px-14 py-9 flex flex-col justify-center">
            <div className="border-b border-[#d5ddf0] pb-3 mb-5">
              <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#7a5c45]">
                PHIẾU ĐĂNG KÝ · LIÊN 1
              </p>
            </div>

            <h1 className="font-clarune-condensed font-bold text-[36px] leading-[44px] text-[#161a24]">
              Tạo tài khoản
            </h1>
            <p className="text-[14px] text-[#4f5a73] mt-1 mb-4">
              Dành cho khách hàng. Tài khoản nhân viên do quản trị viên cấp.
            </p>

            {errorMsg && (
              <div role="alert" className="mb-3 p-3 rounded-[6px] bg-[#fce9ec] border border-[#f5c2ca] text-[#9e1028] text-[13px] flex items-start gap-2">
                <AlertCircle aria-hidden="true" className="w-4 h-4 shrink-0 mt-0.5" />
                <span>{errorMsg}</span>
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-3">
              <div className="space-y-1">
                <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="reg-name">
                  Họ và tên
                </label>
                <input
                  id="reg-name"
                  type="text"
                  required
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="Khách hàng mẫu"
                  className="w-full h-11 px-3 bg-white border border-[#7585b2] rounded-[6px] text-base sm:text-[14px] text-[#161a24] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                />
              </div>

              <div className="space-y-1">
                <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="reg-email">
                  Email
                </label>
                <input
                  id="reg-email"
                  type="email"
                  autoComplete="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="khachhang.mau@vidu.vn"
                  className="w-full h-11 px-3 bg-white border border-[#7585b2] rounded-[6px] text-base sm:text-[14px] text-[#161a24] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                />
              </div>

              <div className="space-y-1">
                <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="reg-password">
                  Mật khẩu
                </label>
                <div className="relative">
                  <input
                    id="reg-password"
                    type={showPassword ? 'text' : 'password'}
                    autoComplete="new-password"
                    required
                    minLength={8}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Tối thiểu 8 ký tự"
                    className="w-full h-11 pl-3 pr-11 bg-white border border-[#7585b2] rounded-[6px] text-base sm:text-base sm:text-[14px] text-[#161a24] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((prev) => !prev)}
                    aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
                    className="absolute right-0 top-0 grid h-11 w-11 place-items-center rounded-[6px] text-[#4f5a73] hover:text-[#161a24]"
                  >
                    {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
                <p className="text-[12px] text-[#4f5a73]">
                  Dùng mật khẩu khó đoán (tối thiểu 8 ký tự) và không dùng lại ở nơi khác.
                </p>
              </div>

              <div className="space-y-1">
                <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="reg-confirm">
                  Nhập lại mật khẩu
                </label>
                <input
                  id="reg-confirm"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="new-password"
                  required
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  placeholder="Nhập lại mật khẩu"
                  className="w-full h-11 px-3 bg-white border border-[#7585b2] rounded-[6px] text-base sm:text-[14px] text-[#161a24] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                />
              </div>

              <button
                type="submit"
                disabled={loading}
                aria-label={loading ? 'Đang tạo tài khoản…' : undefined}
                className="w-full h-11 bg-[#1d3fa8] hover:bg-[#16338a] disabled:opacity-60 text-white font-semibold text-[14px] rounded-[6px] transition flex items-center justify-center gap-2 mt-1"
              >
                {loading && <Loader2 aria-hidden="true" className="w-4 h-4 animate-spin" />}
                <span role={loading ? 'status' : undefined}>{loading ? 'Đang tạo tài khoản…' : 'Tạo tài khoản'}</span>
              </button>
            </form>

            <div className="mt-4 flex items-center gap-1.5 text-[14px]">
              <span className="text-[#4f5a73]">Đã có tài khoản?</span>
              <button
                type="button"
                onClick={onNavigateLogin}
                className="min-h-11 font-semibold text-[#1d3fa8] hover:text-[#16338a]"
              >
                Đăng nhập
              </button>
            </div>
          </div>
        </div>
      </div>

      <p className="text-[13px] text-[#c9d4f5] text-center mt-4 md:mt-14">
        Dành cho khách hàng và nhân viên chăm sóc khách hàng của chuỗi điện máy Clarune
      </p>
    </div>
  );
};
