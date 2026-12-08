import React, { useState } from 'react';
import { AlertCircle, ArrowLeft, CheckCircle2, Loader2, LogOut } from 'lucide-react';
import { ApiClientError, identityApi } from '../../services';
import { UserProfileDto } from '../../types/api';

interface ProfileViewProps {
  user: UserProfileDto;
  onUserUpdated: (updated: UserProfileDto) => void;
  onLogout: () => void;
  onBack?: () => void;
  isDemoMode?: boolean;
}

const ROLE_LABELS = {
  CUSTOMER: { card: 'THẺ KHÁCH HÀNG', badge: 'Khách hàng', stubBg: 'bg-[#e1f2f8]', stubBorder: 'border-[#96cfe0]', fg: 'text-[#0b6680]' },
  AGENT: { card: 'THẺ NHÂN VIÊN', badge: 'Nhân viên hỗ trợ', stubBg: 'bg-[#eef2fb]', stubBorder: 'border-[#afbde3]', fg: 'text-[#1d3fa8]' },
  ADMIN: { card: 'THẺ QUẢN TRỊ VIÊN', badge: 'Quản trị viên', stubBg: 'bg-[#eef2fb]', stubBorder: 'border-[#afbde3]', fg: 'text-[#1d3fa8]' },
} as const;

const BARCODE_WIDTHS = [3, 1, 2, 1, 4, 1, 2, 1, 1, 3, 1, 2, 4, 1, 2, 1, 3, 1, 2, 1, 1, 3, 2, 1];

/**
 * Figma ver3 Screen I03 (Customer) / I04 (Agent & Admin) — Hồ sơ cá nhân & Đổi mật khẩu (UC-03).
 */
export const ProfileView: React.FC<ProfileViewProps> = ({
  user,
  onUserUpdated,
  onLogout,
  onBack,
  isDemoMode = false,
}) => {
  const [fullName, setFullName] = useState(user.fullName);
  const [savingProfile, setSavingProfile] = useState(false);
  const [profileMsg, setProfileMsg] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);
  const [passwordMsg, setPasswordMsg] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const roleStyle = ROLE_LABELS[user.role];
  const joinedDate = new Date(user.createdAt).toLocaleDateString('vi-VN');

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setProfileMsg(null);
    if (fullName.trim().length < 2) {
      setProfileMsg({ type: 'err', text: 'Họ và tên phải có ít nhất 2 ký tự.' });
      return;
    }

    setSavingProfile(true);
    try {
      if (isDemoMode) {
        onUserUpdated({ ...user, fullName: fullName.trim() });
        setProfileMsg({ type: 'ok', text: 'Đã cập nhật hồ sơ (Chế độ Demo).' });
      } else {
        const updated = await identityApi.updateMyProfile({ fullName: fullName.trim() });
        onUserUpdated(updated);
        setProfileMsg({ type: 'ok', text: 'Đã lưu thay đổi thông tin cá nhân.' });
      }
    } catch (err) {
      const msg = err instanceof ApiClientError ? err.message : 'Không thể cập nhật hồ sơ.';
      setProfileMsg({ type: 'err', text: msg });
    } finally {
      setSavingProfile(false);
    }
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setPasswordMsg(null);

    if (newPassword.length < 8) {
      setPasswordMsg({ type: 'err', text: 'Mật khẩu mới phải có ít nhất 8 ký tự.' });
      return;
    }
    if (newPassword !== confirmPassword) {
      setPasswordMsg({ type: 'err', text: 'Mật khẩu mới và nhập lại mật khẩu không khớp.' });
      return;
    }

    setSavingPassword(true);
    try {
      if (isDemoMode) {
        setPasswordMsg({ type: 'ok', text: 'Đã đổi mật khẩu thành công (Chế độ Demo).' });
      } else {
        await identityApi.changeMyPassword({
          currentPassword,
          newPassword,
          confirmPassword,
        });
        setPasswordMsg({ type: 'ok', text: 'Đã đổi mật khẩu thành công.' });
      }
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (err) {
      const msg = err instanceof ApiClientError ? err.message : 'Không thể đổi mật khẩu.';
      setPasswordMsg({ type: 'err', text: msg });
    } finally {
      setSavingPassword(false);
    }
  };

  return (
    <div className="flex-1 bg-[#f5f7fc] min-h-[calc(100vh-3.5rem)] overflow-y-auto">
      {/* Top Cobalt Banner (Figma I03) */}
      <div className="bg-[#1d3fa8] px-6 sm:px-10 pt-6 pb-12 text-white relative overflow-hidden">
        <div className="max-w-6xl mx-auto flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div>
            {onBack && (
              <button
                type="button"
                onClick={onBack}
                className="inline-flex items-center gap-1.5 mb-2 text-[13px] font-semibold text-[#e8eeff] hover:text-white transition"
              >
                <ArrowLeft className="w-4 h-4" />
                <span>Quay lại danh sách</span>
              </button>
            )}
            <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#c9d4f5]">
              TÀI KHOẢN CLARUNE
            </p>
            <h1 className="font-clarune-condensed font-bold text-[36px] leading-[44px]">
              Hồ sơ của tôi
            </h1>
          </div>
          <button
            type="button"
            onClick={onLogout}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-[6px] bg-white/10 hover:bg-white/20 border border-white/25 text-[13px] font-semibold transition self-start sm:self-auto"
          >
            <LogOut className="w-4 h-4" />
            <span>Đăng xuất</span>
          </button>
        </div>

        {/* Perforated strip */}
        <div
          aria-hidden
          className="absolute bottom-2 left-0 right-0 flex justify-between px-4 opacity-90 pointer-events-none"
        >
          {Array.from({ length: 36 }).map((_, idx) => (
            <span key={idx} className="w-2 h-2 rounded-full bg-[#f5f7fc]" />
          ))}
        </div>
      </div>

      {/* Main Content */}
      <div className="max-w-6xl mx-auto px-4 sm:px-10 py-8 grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        {/* Left Column: Account Card + Security Note */}
        <div className="lg:col-span-4 space-y-6">
          <div className="bg-white border border-[#d5ddf0] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_16px_36px_rgba(22,26,36,0.14)] overflow-hidden lg:-rotate-1">
            <div className={`${roleStyle.stubBg} ${roleStyle.stubBorder} border-b-2 border-dashed p-6 relative`}>
              <span className="absolute right-5 top-5 w-4 h-4 rounded-full border-2 border-[#7585b2]/50 bg-[#f5f7fc]" />
              <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#7a5c45]">
                {roleStyle.card}
              </p>
              <p className={`font-clarune-condensed font-bold text-[30px] leading-[36px] mt-1 ${roleStyle.fg}`}>
                {user.fullName}
              </p>
              <p className="text-[13px] text-[#4f5a73] mt-0.5">{user.email}</p>
            </div>

            <div className="p-6 space-y-4">
              <div className="flex gap-8">
                <div>
                  <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#7a5c45]">
                    VAI TRÒ
                  </p>
                  <p className="font-semibold text-[14px] text-[#161a24] mt-0.5">{roleStyle.badge}</p>
                </div>
                <div>
                  <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#7a5c45]">
                    THAM GIA
                  </p>
                  <p className="font-semibold text-[14px] text-[#161a24] mt-0.5">{joinedDate}</p>
                </div>
              </div>

              <div className="flex items-start gap-[3px] pt-1" aria-hidden>
                {BARCODE_WIDTHS.map((w, idx) => (
                  <div key={idx} className="bg-[#1d3fa8] h-6" style={{ width: `${w}px` }} />
                ))}
              </div>
            </div>
          </div>

          <div className="bg-[#fff4db] border border-[#f0db9d] rounded-[6px] p-4 shadow-sm lg:rotate-1">
            <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#8a5a00]">
              GHI CHÚ BẢO MẬT
            </p>
            <p className="text-[13px] text-[#4f5a73] mt-1 leading-[20px]">
              Nhân viên Clarune không bao giờ hỏi mật khẩu của bạn. Nếu nghi mật khẩu bị lộ, hãy đổi ngay ở mục 02.
            </p>
          </div>
        </div>

        {/* Right Column: Cream Paper Form */}
        <div className="lg:col-span-8 relative">
          <div
            aria-hidden
            className="hidden sm:block absolute inset-0 bg-[#fce9ec] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_20px_44px_rgba(22,26,36,0.16)] rotate-[0.6deg] translate-y-1.5"
          />

          <div className="relative z-10 bg-[#fff9ec] border border-[#d5ddf0] rounded-[8px] shadow-[0_2px_4px_rgba(22,26,36,0.08),0_20px_44px_rgba(22,26,36,0.16)] overflow-hidden">
            {/* Section 01: Personal Info */}
            <form onSubmit={handleSaveProfile} className="p-6 space-y-4">
              <div className="border-b border-[#d5ddf0] pb-3">
                <p className="font-clarune-condensed font-semibold text-[12px] tracking-[0.72px] text-[#7a5c45]">
                  HỒ SƠ CÁ NHÂN · LIÊN 1
                </p>
              </div>

              <div className="flex items-center gap-3">
                <span className="font-clarune-condensed font-bold text-[20px] text-[#1d3fa8]">01</span>
                <h2 className="font-semibold text-[16px] text-[#161a24]">Thông tin cá nhân</h2>
              </div>

              {profileMsg && (
                <div
                  className={`p-3 rounded-[6px] text-[13px] flex items-center gap-2 ${
                    profileMsg.type === 'ok'
                      ? 'bg-emerald-50 border border-emerald-200 text-emerald-800'
                      : 'bg-[#fce9ec] border border-[#f5c2ca] text-[#9e1028]'
                  }`}
                >
                  {profileMsg.type === 'ok' ? (
                    <CheckCircle2 className="w-4 h-4 shrink-0" />
                  ) : (
                    <AlertCircle className="w-4 h-4 shrink-0" />
                  )}
                  <span>{profileMsg.text}</span>
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div className="space-y-1.5">
                  <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="profile-name">
                    Họ và tên
                  </label>
                  <input
                    id="profile-name"
                    type="text"
                    required
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    className="w-full h-[44px] px-3 bg-white border border-[#7585b2] rounded-[6px] text-[14px] text-[#161a24] focus:outline-none focus:ring-2 focus:ring-[#1d3fa8]/20 focus:border-[#1d3fa8]"
                  />
                </div>

                <div className="space-y-1.5">
                  <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="profile-email">
                    Email
                  </label>
                  <input
                    id="profile-email"
                    type="email"
                    disabled
                    value={user.email}
                    className="w-full h-[44px] px-3 bg-[#eef2fb] border border-[#d5ddf0] rounded-[6px] text-[14px] text-[#4f5a73] cursor-not-allowed"
                  />
                  <p className="text-[12px] text-[#4f5a73]">
                    Email dùng để đăng nhập, không thay đổi được.
                  </p>
                </div>
              </div>

              <div className="flex justify-end">
                <button
                  type="submit"
                  disabled={savingProfile}
                  className="h-[40px] px-5 bg-[#1d3fa8] hover:bg-[#16338a] disabled:opacity-60 text-white font-semibold text-[14px] rounded-[6px] transition flex items-center gap-2"
                >
                  {savingProfile && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>Lưu thay đổi</span>
                </button>
              </div>
            </form>

            {/* Section 02: Change Password */}
            <form
              onSubmit={handleChangePassword}
              className="p-6 space-y-4 border-t-2 border-dashed border-[#afbde3] relative"
            >
              <div className="flex items-center gap-3">
                <span className="font-clarune-condensed font-bold text-[20px] text-[#1d3fa8]">02</span>
                <h2 className="font-semibold text-[16px] text-[#161a24]">Mật khẩu</h2>
              </div>

              {passwordMsg && (
                <div
                  className={`p-3 rounded-[6px] text-[13px] flex items-center gap-2 ${
                    passwordMsg.type === 'ok'
                      ? 'bg-emerald-50 border border-emerald-200 text-emerald-800'
                      : 'bg-[#fce9ec] border border-[#f5c2ca] text-[#9e1028]'
                  }`}
                >
                  {passwordMsg.type === 'ok' ? (
                    <CheckCircle2 className="w-4 h-4 shrink-0" />
                  ) : (
                    <AlertCircle className="w-4 h-4 shrink-0" />
                  )}
                  <span>{passwordMsg.text}</span>
                </div>
              )}

              <div className="space-y-1.5">
                <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="pw-current">
                  Mật khẩu hiện tại
                </label>
                <input
                  id="pw-current"
                  type="password"
                  required
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  placeholder="••••••••••"
                  className="w-full h-[44px] px-3 bg-white border border-[#7585b2] rounded-[6px] text-[14px] text-[#161a24] focus:outline-none focus:ring-2 focus:ring-[#1d3fa8]/20 focus:border-[#1d3fa8]"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div className="space-y-1.5">
                  <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="pw-new">
                    Mật khẩu mới
                  </label>
                  <input
                    id="pw-new"
                    type="password"
                    required
                    minLength={8}
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="Tối thiểu 8 ký tự"
                    className="w-full h-[44px] px-3 bg-white border border-[#7585b2] rounded-[6px] text-[14px] text-[#161a24] focus:outline-none focus:ring-2 focus:ring-[#1d3fa8]/20 focus:border-[#1d3fa8]"
                  />
                </div>

                <div className="space-y-1.5">
                  <label className="block font-semibold text-[14px] text-[#161a24]" htmlFor="pw-confirm">
                    Nhập lại mật khẩu mới
                  </label>
                  <input
                    id="pw-confirm"
                    type="password"
                    required
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    placeholder="Nhập lại mật khẩu mới"
                    className="w-full h-[44px] px-3 bg-white border border-[#7585b2] rounded-[6px] text-[14px] text-[#161a24] focus:outline-none focus:ring-2 focus:ring-[#1d3fa8]/20 focus:border-[#1d3fa8]"
                  />
                </div>
              </div>

              <div className="flex justify-end">
                <button
                  type="submit"
                  disabled={savingPassword}
                  className="h-[40px] px-5 bg-[#1d3fa8] hover:bg-[#16338a] disabled:opacity-60 text-white font-semibold text-[14px] rounded-[6px] transition flex items-center gap-2"
                >
                  {savingPassword && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>Đổi mật khẩu</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
};
