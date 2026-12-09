import React, { useEffect, useMemo, useState } from 'react';
import { AlertCircle, CheckCircle2, Loader2, Lock, Search, Unlock, UserPlus } from 'lucide-react';
import { AgentStatusFilter, AgentSummaryDto } from '../../types/api';
import { User, UserRole } from '../../types';
import { ApiClientError, identityApi } from '../../services';

interface AdminUserViewProps {
  /** Demo-mode fallback list & handlers (used when Backend is not connected) */
  users: User[];
  onToggleUserActive: (userId: string) => void;
  onCreateAgent: (name: string, email: string, role: UserRole) => void;
  isLiveAuth?: boolean;
}

/**
 * Figma ver3 Screen D02 (Nhân viên), D02-Thêm, D02-Vô hiệu hóa (UC-04).
 */
export const AdminUserView: React.FC<AdminUserViewProps> = ({
  users,
  onToggleUserActive,
  onCreateAgent,
  isLiveAuth = false,
}) => {
  const [liveAgents, setLiveAgents] = useState<AgentSummaryDto[]>([]);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [unlockingId, setUnlockingId] = useState<string | null>(null);

  const [statusFilter, setStatusFilter] = useState<AgentStatusFilter>('ALL');
  const [searchTerm, setSearchTerm] = useState('');

  // Create modal state (D02-Thêm)
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [newName, setNewName] = useState('');
  const [newEmail, setNewEmail] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [createError, setCreateError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // Confirm disable/enable modal state (D02-Vô hiệu hóa)
  const [confirmTarget, setConfirmTarget] = useState<{
    id: string;
    name: string;
    currentlyEnabled: boolean;
  } | null>(null);

  const fetchLiveAgents = async () => {
    if (!isLiveAuth) return;
    setLoading(true);
    setErrorMsg(null);
    try {
      const res = await identityApi.listAgents(statusFilter, 0, 50);
      setLiveAgents(res.data);
    } catch (err) {
      setErrorMsg(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách nhân viên.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key !== 'Escape' || submitting) return;
      setShowCreateModal(false);
      setConfirmTarget(null);
    };
    document.addEventListener('keydown', closeOnEscape);
    return () => document.removeEventListener('keydown', closeOnEscape);
  }, [submitting]);

  useEffect(() => {
    fetchLiveAgents();
  }, [isLiveAuth, statusFilter]);

  const displayedCards = useMemo(() => {
    const source: Array<{
      id: string;
      fullName: string;
      email: string;
      enabled: boolean;
      locked: boolean;
      lockedUntil: string | null;
      openTicketCount: number;
      createdAt: string;
    }> = isLiveAuth
      ? liveAgents.map((a) => ({
          id: a.id,
          fullName: a.fullName,
          email: a.email,
          enabled: a.enabled,
          locked: Boolean(a.locked),
          lockedUntil: a.lockedUntil ?? null,
          openTicketCount: a.openTicketCount ?? 0,
          createdAt: a.createdAt,
        }))
      : users
          .filter((u) => u.role === 'AGENT')
          .filter((u) => {
            if (statusFilter === 'ACTIVE') return u.active;
            if (statusFilter === 'INACTIVE') return !u.active;
            return true;
          })
          .map((u) => ({
            id: u.id,
            fullName: u.name,
            email: u.email,
            enabled: u.active,
            locked: false,
            lockedUntil: null,
            openTicketCount: 0,
            createdAt: new Date().toISOString(),
          }));

    const q = searchTerm.trim().toLowerCase();
    if (!q) return source;
    return source.filter(
      (a) => a.fullName.toLowerCase().includes(q) || a.email.toLowerCase().includes(q)
    );
  }, [isLiveAuth, liveAgents, users, statusFilter, searchTerm]);

  const counts = useMemo(() => {
    if (isLiveAuth) {
      const active = liveAgents.filter((a) => a.enabled).length;
      const inactive = liveAgents.filter((a) => !a.enabled).length;
      return { all: liveAgents.length, active, inactive };
    }
    const agents = users.filter((u) => u.role === 'AGENT');
    return {
      all: agents.length,
      active: agents.filter((a) => a.active).length,
      inactive: agents.filter((a) => !a.active).length,
    };
  }, [isLiveAuth, liveAgents, users]);

  const handleCreateSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setCreateError(null);

    if (newName.trim().length < 2) {
      setCreateError('Họ và tên phải có ít nhất 2 ký tự.');
      return;
    }
    if (!newEmail.trim()) {
      setCreateError('Email không được để trống.');
      return;
    }
    if (isLiveAuth && !/^(?=.*[A-Za-z])(?=.*\d).{8,100}$/.test(newPassword)) {
      setCreateError('Mật khẩu phải có ít nhất 8 ký tự, gồm cả chữ cái và chữ số.');
      return;
    }

    setSubmitting(true);
    try {
      if (isLiveAuth) {
        await identityApi.createAgent({
          fullName: newName.trim(),
          email: newEmail.trim(),
          password: newPassword,
        });
        await fetchLiveAgents();
      } else {
        onCreateAgent(newName.trim(), newEmail.trim(), 'AGENT');
      }
      setShowCreateModal(false);
      setNewName('');
      setNewEmail('');
      setNewPassword('');
    } catch (err) {
      if (err instanceof ApiClientError && err.code === 'EMAIL_ALREADY_EXISTS') {
        setCreateError('Email này đã tồn tại trên hệ thống.');
      } else {
        setCreateError(err instanceof ApiClientError ? err.message : 'Không thể tạo nhân viên.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  const handleUnlockAgent = async (agentId: string, agentName: string) => {
    if (!isLiveAuth || unlockingId) return;
    setUnlockingId(agentId);
    setErrorMsg(null);
    setSuccessMsg(null);
    try {
      await identityApi.unlockUser(agentId);
      await fetchLiveAgents();
      setSuccessMsg(`Đã mở khóa tài khoản "${agentName}".`);
    } catch (err) {
      setErrorMsg(err instanceof ApiClientError ? err.message : 'Không thể mở khóa tài khoản.');
    } finally {
      setUnlockingId(null);
    }
  };

  const formatLockUntil = (iso: string | null) => {
    if (!iso) return null;
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) return null;
    return d.toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' });
  };

  const handleConfirmToggle = async () => {
    if (!confirmTarget) return;
    setSubmitting(true);
    try {
      if (isLiveAuth) {
        await identityApi.setAgentEnabled(confirmTarget.id, {
          enabled: !confirmTarget.currentlyEnabled,
        });
        await fetchLiveAgents();
      } else {
        onToggleUserActive(confirmTarget.id);
      }
      setConfirmTarget(null);
    } catch (err) {
      setErrorMsg(err instanceof ApiClientError ? err.message : 'Không thể cập nhật trạng thái nhân viên.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex-1 bg-[#f5f7fc] h-[calc(100vh-3.5rem)] overflow-y-auto px-6 sm:px-10 py-7 space-y-5 text-left">
      {/* Header (Figma D02) */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-clarune-condensed font-bold text-[34px] leading-[40px] text-[#161a24]">
            Nhân viên
          </h1>
          <p className="text-[13px] text-[#4f5a73] mt-1">
            Tạo tài khoản cho nhân viên hỗ trợ, vô hiệu hóa hoặc kích hoạt lại khi cần.
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            setCreateError(null);
            setShowCreateModal(true);
          }}
          className="inline-flex items-center gap-2 h-[40px] px-4 bg-[#1d3fa8] hover:bg-[#16338a] text-white text-[14px] font-semibold rounded-[6px] transition self-start sm:self-auto"
        >
          <UserPlus className="w-4 h-4" />
          <span>Thêm nhân viên</span>
        </button>
      </div>

      {/* Filter Tabs */}
      <div className="border-b border-[#d5ddf0] flex items-center gap-2 overflow-x-auto whitespace-nowrap">
        {(
          [
            { key: 'ALL', label: `Tất cả${statusFilter === 'ALL' ? ` (${counts.all})` : ''}` },
            { key: 'ACTIVE', label: 'Đang hoạt động' },
            { key: 'INACTIVE', label: 'Đã vô hiệu hóa' },
          ] as const
        ).map((tab) => {
          const active = statusFilter === tab.key;
          return (
            <button
              key={tab.key}
              type="button"
              onClick={() => setStatusFilter(tab.key)}
              className={`px-3 pt-2 pb-2.5 text-[14px] font-medium border-b-2 transition ${
                active
                  ? 'border-[#1d3fa8] text-[#1d3fa8] font-semibold'
                  : 'border-transparent text-[#4f5a73] hover:text-[#161a24]'
              }`}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      {/* Search Bar */}
      <div className="relative">
        <Search className="w-4 h-4 text-[#4f5a73] absolute left-3.5 top-1/2 -translate-y-1/2" />
        <input
          type="text"
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          placeholder="Tìm theo tên hoặc email"
          className="w-full h-[40px] pl-10 pr-4 bg-white border border-[#7585b2] rounded-[6px] text-[13px] text-[#161a24] focus:outline-none focus:border-[#1d3fa8]"
        />
      </div>

      {errorMsg && (
        <div className="p-3 rounded-[6px] bg-[#fce9ec] border border-[#f5c2ca] text-[#9e1028] text-[13px] flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{errorMsg}</span>
        </div>
      )}

      {successMsg && (
        <div className="p-3 rounded-[6px] bg-[#eaf7f0] border border-[#b7e4cb] text-[#145334] text-[13px] flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 shrink-0" />
          <span>{successMsg}</span>
        </div>
      )}

      {loading ? (
        <div className="py-12 flex items-center justify-center text-[#4f5a73] text-[13px] gap-2">
          <Loader2 className="w-4 h-4 animate-spin text-[#1d3fa8]" />
          <span>Đang tải danh sách nhân viên...</span>
        </div>
      ) : displayedCards.length === 0 ? (
        <div className="py-12 text-center bg-white border border-[#d5ddf0] rounded-[8px] text-[13px] text-[#4f5a73]">
          Không có nhân viên nào phù hợp với bộ lọc hiện tại.
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6 pt-2">
          {displayedCards.map((agent, idx) => (
            <div
              key={agent.id}
              className={`bg-white border border-[#d5ddf0] rounded-[10px] shadow-[0_8px_20px_rgba(22,26,36,0.06)] flex flex-col relative transition hover:shadow-[0_12px_28px_rgba(22,26,36,0.1)] ${
                !agent.enabled ? 'opacity-85 bg-[#f8faff]' : ''
              } ${idx % 2 === 0 ? 'lg:-rotate-[0.5deg]' : 'lg:rotate-[0.5deg]'}`}
            >
              {/* Lanyard slot (Khe đeo thẻ) */}
              <div className="pt-4 flex justify-center">
                <span className="w-10 h-2 rounded-[4px] bg-[#f5f7fc] border border-[#d5ddf0] shadow-inner" />
              </div>

              {/* Card Header */}
              <div className="px-5 pt-3 pb-4">
                <p className="font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#7a5c45]">
                  THẺ NHÂN VIÊN
                </p>
                <p
                  className={`font-clarune-condensed font-bold text-[22px] leading-[28px] mt-0.5 ${
                    agent.enabled ? 'text-[#1d3fa8]' : 'text-[#4f5a73]'
                  }`}
                >
                  {agent.fullName}
                </p>
                <p className="text-[12px] text-[#4f5a73] truncate">{agent.email}</p>
              </div>

              {/* Dashed Tear Line with Notches */}
              <div className="border-t border-dashed border-[#afbde3] relative">
                <span className="absolute -left-2 -top-2 w-3.5 h-3.5 rounded-full bg-[#f5f7fc] border-r border-[#d5ddf0]" />
                <span className="absolute -right-2 -top-2 w-3.5 h-3.5 rounded-full bg-[#f5f7fc] border-l border-[#d5ddf0]" />
              </div>

              {/* Card Body */}
              <div className="p-5 space-y-4 flex-1 flex flex-col justify-between">
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <p className="font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#7a5c45]">
                      PHIẾU ĐANG MỞ
                    </p>
                    <p className="font-clarune-condensed font-bold text-[26px] leading-[32px] text-[#161a24] mt-0.5">
                      {agent.openTicketCount}
                    </p>
                  </div>
                  <div>
                    <p className="font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#7a5c45]">
                      NGÀY TẠO
                    </p>
                    <p className="font-semibold text-[13px] text-[#161a24] mt-1">
                      {new Date(agent.createdAt).toLocaleDateString('vi-VN')}
                    </p>
                  </div>
                </div>

                {/* Lockout Banner & Manual Unlock (SCRUM-68) */}
                {agent.locked && (
                  <div className="rounded-[6px] bg-[#fff4e5] border border-[#f3c68f] px-3 py-2 flex items-center justify-between gap-2">
                    <div className="flex items-center gap-1.5 text-[12px] font-medium text-[#8a4b08] min-w-0">
                      <Lock className="w-3.5 h-3.5 shrink-0" />
                      <span className="truncate">
                        {formatLockUntil(agent.lockedUntil)
                          ? `Bị khóa đến ${formatLockUntil(agent.lockedUntil)}`
                          : 'Đang bị khóa tạm thời'}
                      </span>
                    </div>
                    <button
                      type="button"
                      disabled={unlockingId === agent.id}
                      onClick={() => handleUnlockAgent(agent.id, agent.fullName)}
                      className="inline-flex items-center gap-1 px-2 py-1 rounded-[4px] bg-[#1d3fa8] hover:bg-[#16338a] disabled:opacity-60 text-white text-[11px] font-semibold shrink-0 transition"
                    >
                      {unlockingId === agent.id ? (
                        <Loader2 className="w-3 h-3 animate-spin" />
                      ) : (
                        <Unlock className="w-3 h-3" />
                      )}
                      <span>Mở khóa</span>
                    </button>
                  </div>
                )}

                {/* Status Stamp + Action */}
                <div className="flex items-center justify-between pt-2 gap-2">
                  <span
                    className={`inline-block border-2 px-2.5 py-0.5 rounded-[4px] font-clarune-condensed font-bold text-[13px] tracking-[1px] uppercase ${
                      agent.enabled
                        ? 'border-[#1e7a4c] text-[#1e7a4c]'
                        : 'border-[#4f5a73] text-[#4f5a73]'
                    }`}
                  >
                    {agent.enabled ? 'Hoạt động' : 'Vô hiệu hóa'}
                  </span>

                  <button
                    type="button"
                    onClick={() =>
                      setConfirmTarget({
                        id: agent.id,
                        name: agent.fullName,
                        currentlyEnabled: agent.enabled,
                      })
                    }
                    className={`text-[13px] font-semibold transition ${
                      agent.enabled
                        ? 'text-[#4f5a73] hover:text-[#c8102e]'
                        : 'text-[#1d3fa8] hover:text-[#16338a]'
                    }`}
                  >
                    {agent.enabled ? 'Vô hiệu hóa' : 'Kích hoạt lại'}
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Modal D02-Thêm: Tạo nhân viên hỗ trợ */}
      {showCreateModal && (
        <div className="fixed inset-0 !m-0 bg-[#161a24]/50 backdrop-blur-xs flex items-center justify-center z-50 p-4">
          <div className="bg-[#fff9ec] border border-[#d5ddf0] rounded-[8px] max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-[#d5ddf0] pb-3">
              <div>
                <p className="font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#7a5c45]">
                  CẤP TÀI KHOẢN MỚI
                </p>
                <h3 className="font-clarune-condensed font-bold text-[24px] leading-[30px] text-[#161a24]">
                  Thêm nhân viên hỗ trợ
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setShowCreateModal(false)}
                className="text-[#4f5a73] hover:text-[#161a24] text-sm px-2 py-1"
              >
                ✕
              </button>
            </div>

            {createError && (
              <div className="p-3 rounded-[6px] bg-[#fce9ec] border border-[#f5c2ca] text-[#9e1028] text-[13px]">
                {createError}
              </div>
            )}

            <form onSubmit={handleCreateSubmit} noValidate className="space-y-3">
              <div className="space-y-1">
                <label className="block font-semibold text-[13px] text-[#161a24]">Họ và tên</label>
                <input
                  type="text"
                  value={newName}
                  onChange={(e) => setNewName(e.target.value)}
                  placeholder="Ví dụ: Trần Quốc Bảo"
                  className="w-full h-[42px] px-3 bg-white border border-[#7585b2] rounded-[6px] text-[14px] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                />
              </div>

              <div className="space-y-1">
                <label className="block font-semibold text-[13px] text-[#161a24]">Email</label>
                <input
                  type="email"
                  value={newEmail}
                  onChange={(e) => setNewEmail(e.target.value)}
                  placeholder="bao.tran@clarune.vn"
                  className="w-full h-[42px] px-3 bg-white border border-[#7585b2] rounded-[6px] text-[14px] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                />
              </div>

              <div className="space-y-1">
                <label className="block font-semibold text-[13px] text-[#161a24]">
                  Mật khẩu khởi tạo
                </label>
                <input
                  type="password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  placeholder="Tối thiểu 8 ký tự, gồm chữ và số"
                  className="w-full h-[42px] px-3 bg-white border border-[#7585b2] rounded-[6px] text-[14px] placeholder:text-[#5c6882] focus:outline-none focus:border-[#1d3fa8]"
                />
                <p className="text-[12px] text-[#4f5a73]">
                  Ít nhất 8 ký tự, bao gồm cả chữ cái và chữ số.
                </p>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setShowCreateModal(false)}
                  className="h-[40px] px-4 border border-[#d5ddf0] bg-white rounded-[6px] text-[13px] font-semibold text-[#4f5a73] hover:bg-slate-50"
                >
                  Hủy
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="h-[40px] px-5 bg-[#1d3fa8] hover:bg-[#16338a] disabled:opacity-60 text-white rounded-[6px] text-[13px] font-semibold flex items-center gap-2"
                >
                  {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>Tạo nhân viên</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal D02-Vô hiệu hóa / Kích hoạt lại */}
      {confirmTarget && (
        <div className="fixed inset-0 !m-0 bg-[#161a24]/50 backdrop-blur-xs flex items-center justify-center z-50 p-4">
          <div className="bg-[#fff9ec] border border-[#d5ddf0] rounded-[8px] max-w-md w-full p-6 space-y-4 shadow-xl">
            <h3 className="font-clarune-condensed font-bold text-[24px] text-[#161a24]">
              {confirmTarget.currentlyEnabled
                ? 'Xác nhận vô hiệu hóa nhân viên?'
                : 'Kích hoạt lại tài khoản nhân viên?'}
            </h3>
            <p className="text-[14px] text-[#4f5a73] leading-[22px]">
              {confirmTarget.currentlyEnabled
                ? `Tài khoản "${confirmTarget.name}" sẽ bị thu hồi toàn bộ phiên đăng nhập ngay lập tức và không thể truy cập hệ thống cho đến khi được kích hoạt lại.`
                : `Tài khoản "${confirmTarget.name}" sẽ được phép đăng nhập và xử lý phiếu hỗ trợ trở lại.`}
            </p>
            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setConfirmTarget(null)}
                className="h-[40px] px-4 border border-[#d5ddf0] bg-white rounded-[6px] text-[13px] font-semibold text-[#4f5a73]"
              >
                Hủy
              </button>
              <button
                type="button"
                disabled={submitting}
                onClick={handleConfirmToggle}
                className={`h-[40px] px-5 text-white rounded-[6px] text-[13px] font-semibold flex items-center gap-2 ${
                  confirmTarget.currentlyEnabled
                    ? 'bg-[#c8102e] hover:bg-[#a60d26]'
                    : 'bg-[#1e7a4c] hover:bg-[#17613c]'
                }`}
              >
                {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
                <span>
                  {confirmTarget.currentlyEnabled ? 'Vô hiệu hóa ngay' : 'Kích hoạt lại'}
                </span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
