import { passwordHint, passwordProblem } from '../identity/authForm';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AlertCircle, Loader2, Search, UserPlus, X } from 'lucide-react';
import { AgentStatusFilter, AgentSummaryDto, PageMetadata } from '../../types/api';
import { User, UserRole } from '../../types';
import { ApiClientError, identityApi } from '../../services';
import { formatClock } from '../../lib/formatTime';
import { Pagination } from '../../components/common';
import { PasswordVisibilityButton } from '../../components/common/PasswordVisibilityButton';

const AGENT_PAGE_SIZE = 6;

interface AdminUserViewProps {
  /** Demo-mode fallback list & handlers (used when Backend is not connected) */
  users: User[];
  onToggleUserActive: (userId: string) => void;
  onCreateAgent: (name: string, email: string, role: UserRole) => void;
  isLiveAuth?: boolean;
}

const dialogClass = '!m-auto w-[calc(100%_-_2rem)] max-w-md overflow-y-auto rounded-lg border border-[#d5ddf0] bg-[#fff9ec] p-4 sm:p-6 space-y-4 shadow-xl backdrop:bg-[#161a24]/50 [overflow-wrap:anywhere]';
const fieldClass = 'w-full h-11 px-3 bg-white border border-[#7585b2] rounded-md text-base sm:text-sm placeholder:text-[#4f5a73] focus:outline-none focus:border-[#1d3fa8]';
const cancelClass = 'min-h-11 px-4 border border-[#afbde3] bg-white rounded-md text-sm font-semibold text-[#4f5a73] hover:bg-[#eef2fb] disabled:opacity-60';
const primaryClass = 'min-h-11 px-4 text-white rounded-md text-sm font-semibold inline-flex items-center justify-center gap-2 disabled:opacity-60';
const createdDate = new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' });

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
  const [livePageMeta, setLivePageMeta] = useState<PageMetadata>({
    number: 0,
    size: AGENT_PAGE_SIZE,
    totalElements: 0,
    totalPages: 0,
  });
  const [liveAgentCount, setLiveAgentCount] = useState<number>();
  const agentListRequest = useRef(0);
  const listAbortRef = useRef<AbortController | null>(null);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [statusFilter, setStatusFilter] = useState<AgentStatusFilter>('ALL');
  const [searchTerm, setSearchTerm] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [page, setPage] = useState(0);

  // Create modal state (D02-Thêm)
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [newName, setNewName] = useState('');
  const [newEmail, setNewEmail] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [createError, setCreateError] = useState<string | null>(null);
  const [toggleError, setToggleError] = useState<string | null>(null);
  const [notice, setNotice] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [unlocking, setUnlocking] = useState('');
  const [unlockError, setUnlockError] = useState('');
  const createDialog = useRef<HTMLDialogElement>(null);
  const toggleDialog = useRef<HTMLDialogElement>(null);

  // Confirm disable/enable modal state (D02-Vô hiệu hóa)
  const [confirmTarget, setConfirmTarget] = useState<{
    id: string;
    name: string;
    currentlyEnabled: boolean;
  } | null>(null);
  const closeCreate = () => { createDialog.current?.close(); setShowCreateModal(false); setShowPassword(false); };
  const closeToggle = () => { toggleDialog.current?.close(); setConfirmTarget(null); };

  const fetchLiveAgents = useCallback(async () => {
    if (!isLiveAuth) return;
    listAbortRef.current?.abort();
    const controller = new AbortController();
    listAbortRef.current = controller;
    const request = ++agentListRequest.current;
    setLoading(true);
    setErrorMsg(null);
    try {
      const listing = identityApi.listAgents(
        statusFilter,
        page,
        AGENT_PAGE_SIZE,
        debouncedSearch || undefined,
        controller.signal,
      );
      // The tab count is optional: its failure or delay must not hide the filtered list.
      void (statusFilter === 'ALL' && !debouncedSearch
        ? listing
        : identityApi.listAgents('ALL', 0, 1, undefined, controller.signal))
        .then(all => all.page.totalElements, () => undefined)
        .then(total => { if (request === agentListRequest.current) setLiveAgentCount(total); });
      const res = await listing;
      if (controller.signal.aborted || request !== agentListRequest.current) return;
      if (page > 0 && res.data.length === 0 && res.page.totalElements > 0 && res.page.totalPages > 0) {
        setPage(res.page.totalPages - 1);
        return;
      }
      setLiveAgents(res.data);
      setLivePageMeta(res.page);
    } catch (err) {
      if (controller.signal.aborted || (err instanceof Error && err.name === 'AbortError') || request !== agentListRequest.current) {
        return;
      }
      setErrorMsg(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách nhân viên.');
    } finally {
      if (!controller.signal.aborted && request === agentListRequest.current) setLoading(false);
    }
  }, [isLiveAuth, statusFilter, page, debouncedSearch]);

  useEffect(() => {
    const trimmed = searchTerm.trim();
    if (trimmed === debouncedSearch) return;
    const timer = setTimeout(() => {
      setDebouncedSearch(trimmed);
      setPage(0);
    }, 250);
    return () => clearTimeout(timer);
  }, [searchTerm, debouncedSearch]);

  useEffect(() => {
    const dialog = createDialog.current;
    dialog?.showModal();
    return () => dialog?.close();
  }, [showCreateModal]);

  useEffect(() => {
    const dialog = toggleDialog.current;
    dialog?.showModal();
    return () => dialog?.close();
  }, [confirmTarget]);

  useEffect(() => {
    void fetchLiveAgents();
    return () => {
      listAbortRef.current?.abort();
    };
  }, [fetchLiveAgents]);

  const demoFilteredCards = useMemo(() => {
    if (isLiveAuth) return [];
    const source = users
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
        openTicketCount: 0,
        createdAt: new Date().toISOString(),
        lockedUntil: null as string | null,
      }));
    const q = searchTerm.trim().toLowerCase();
    if (!q) return source;
    return source.filter((a) => a.fullName.toLowerCase().includes(q) || a.email.toLowerCase().includes(q));
  }, [isLiveAuth, users, statusFilter, searchTerm]);

  const demoPageMeta = useMemo<PageMetadata>(() => {
    const totalElements = demoFilteredCards.length;
    const totalPages = Math.ceil(totalElements / AGENT_PAGE_SIZE);
    const boundedPage = totalPages > 0 ? Math.min(page, totalPages - 1) : 0;
    return {
      number: boundedPage,
      size: AGENT_PAGE_SIZE,
      totalElements,
      totalPages,
    };
  }, [demoFilteredCards.length, page]);

  const displayedCards = useMemo(() => {
    if (isLiveAuth) {
      return liveAgents.map((a) => ({
        id: a.id,
        fullName: a.fullName,
        email: a.email,
        enabled: a.enabled,
        openTicketCount: a.openTicketCount ?? 0,
        createdAt: a.createdAt,
        lockedUntil: a.enabled && a.locked ? a.lockedUntil : null,
      }));
    }
    const start = demoPageMeta.number * AGENT_PAGE_SIZE;
    return demoFilteredCards.slice(start, start + AGENT_PAGE_SIZE);
  }, [isLiveAuth, liveAgents, demoFilteredCards, demoPageMeta.number]);

  const activePageMeta = isLiveAuth ? livePageMeta : demoPageMeta;
  const agentCount = isLiveAuth ? liveAgentCount : users.filter(u => u.role === 'AGENT').length;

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
    const issue = passwordProblem(newPassword);
    if (isLiveAuth && issue) {
      setCreateError(issue);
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
      closeCreate();
      setNewName('');
      setNewEmail('');
      setNewPassword('');
      setNotice('Đã tạo tài khoản nhân viên.');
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

  const handleConfirmToggle = async () => {
    if (!confirmTarget) return;
    setToggleError(null);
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
      closeToggle();
      setNotice(confirmTarget.currentlyEnabled ? 'Đã vô hiệu hóa tài khoản.' : 'Đã kích hoạt lại tài khoản.');
    } catch (err) {
      setToggleError(err instanceof ApiClientError ? err.message : 'Không thể cập nhật trạng thái nhân viên.');
    } finally {
      setSubmitting(false);
    }
  };

  const unlock = async (id: string, name: string) => {
    setNotice('');
    setUnlockError('');
    setUnlocking(id);
    try {
      await identityApi.unlockUser(id);
      setLiveAgents((agents) => agents.map((a) => (a.id === id ? { ...a, locked: false, lockedUntil: null } : a)));
      setNotice(`Đã mở khóa tài khoản ${name}.`);
    } catch (err) {
      setUnlockError(err instanceof ApiClientError ? err.message : 'Không thể mở khóa tài khoản. Vui lòng thử lại.');
    } finally {
      setUnlocking('');
    }
  };

  return (
    <main className="flex-1 min-w-0 bg-[#f5f7fc] h-[calc(100dvh-var(--shell-top))] overflow-y-auto px-4 sm:px-8 py-4 flex flex-col gap-3 text-left">
      {/* Header (Figma D02) */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="font-clarune-condensed font-bold text-[26px] sm:text-[32px] leading-tight text-[#161a24]">
            Nhân viên
          </h1>
          <p className="text-[13px] text-[#4f5a73] mt-0.5">
            Tạo tài khoản cho nhân viên hỗ trợ, vô hiệu hóa hoặc kích hoạt lại khi cần.
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            setCreateError(null);
            setNotice('');
            setShowCreateModal(true);
          }}
          className={`${primaryClass} bg-[#1d3fa8] hover:bg-[#16338a] self-start sm:self-auto`}
        >
          <UserPlus className="w-4 h-4" />
          <span>Thêm nhân viên</span>
        </button>
      </div>

      {/* Combined Filter Tabs & Search Bar */}
      <div className="border-b border-[#d5ddf0] flex flex-col md:flex-row md:items-end justify-between gap-2.5 pb-2">
        <div className="flex flex-wrap items-center gap-x-3 sm:gap-x-5">
          {(
            [
              { key: 'ALL', label: `Tất cả${agentCount === undefined ? '' : ` (${agentCount})`}` },
              { key: 'ACTIVE', label: 'Đang hoạt động' },
              { key: 'INACTIVE', label: 'Đã vô hiệu hóa' },
            ] as const
          ).map((tab) => {
            const active = statusFilter === tab.key;
            return (
              <button
                key={tab.key}
                type="button"
                aria-pressed={active}
                onClick={() => {
                  setStatusFilter(tab.key);
                  setPage(0);
                }}
                className={`min-h-11 xl:min-h-9 px-1 py-1.5 text-[13px] sm:text-sm font-medium border-b-2 transition ${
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

        <div className="relative w-full md:w-64 lg:w-72">
          <Search className="w-4 h-4 text-[#4f5a73] absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            aria-label="Tìm theo tên hoặc email"
            value={searchTerm}
            onChange={(e) => {
              const next = e.target.value;
              setSearchTerm(next);
              if (!isLiveAuth) setPage(0);
            }}
            placeholder="Tìm theo tên hoặc email"
            className="w-full h-11 xl:h-9 pl-9 pr-3 bg-white border border-[#7585b2] rounded-md text-base sm:text-sm placeholder:text-[#4f5a73] focus:outline-none focus:border-[#1d3fa8]"
          />
        </div>
      </div>

      {notice && <p role="status" className="text-sm text-[#1e7a4c]">{notice}</p>}
      {unlockError && <p role="alert" className="text-sm text-[#9e1028]">{unlockError}</p>}
      {errorMsg && (
        <div role="alert" className="p-3 rounded-[6px] bg-[#fce9ec] border border-[#f5c2ca] text-[#9e1028] text-[13px] flex flex-wrap items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{errorMsg}</span>
          <button onClick={() => void fetchLiveAgents()} className={cancelClass}>Tải lại</button>
        </div>
      )}

      {loading ? (
        <div role="status" className="py-12 flex items-center justify-center text-[#4f5a73] text-[13px] gap-2">
          <Loader2 className="w-4 h-4 animate-spin text-[#1d3fa8]" />
          <span>Đang tải danh sách nhân viên…</span>
        </div>
      ) : errorMsg ? null : displayedCards.length === 0 ? (
        <div role="status" className="py-12 text-center bg-white border border-[#d5ddf0] rounded-[8px] text-[13px] text-[#4f5a73]">
          Không có nhân viên nào phù hợp với bộ lọc hiện tại.
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 pt-0.5">
            {displayedCards.map((agent, idx) => (
              <div
                key={agent.id}
                className={`bg-white border border-[#d5ddf0] rounded-[10px] shadow-[0_6px_16px_rgba(22,26,36,0.06)] flex flex-col relative ${
                  !agent.enabled ? 'opacity-85 bg-[#f8faff]' : ''
                } ${idx % 2 === 0 ? 'lg:-rotate-[0.4deg]' : 'lg:rotate-[0.4deg]'}`}
              >
                {/* Lanyard slot (Khe đeo thẻ) */}
                <div className="pt-2.5 flex justify-center">
                  <span className="w-9 h-1.5 rounded-[4px] bg-[#f5f7fc] border border-[#d5ddf0] shadow-inner" />
                </div>

                {/* Card Header */}
                <div className="px-4 pt-1.5 pb-2.5 min-w-0">
                  <p className="font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#7a5c45]">
                    THẺ NHÂN VIÊN
                  </p>
                  <p
                    title={agent.fullName}
                    className={`font-clarune-condensed font-bold text-[20px] leading-[24px] mt-0.5 truncate ${
                      agent.enabled ? 'text-[#1d3fa8]' : 'text-[#4f5a73]'
                    }`}
                  >
                    {agent.fullName}
                  </p>
                  <p title={agent.email} className="text-[12px] text-[#4f5a73] truncate">{agent.email}</p>
                </div>

                {/* Dashed Tear Line with Notches */}
                <div className="border-t border-dashed border-[#afbde3] relative">
                  <span className="absolute -left-2 -top-2 w-3.5 h-3.5 rounded-full bg-[#f5f7fc] border-r border-[#d5ddf0]" />
                  <span className="absolute -right-2 -top-2 w-3.5 h-3.5 rounded-full bg-[#f5f7fc] border-l border-[#d5ddf0]" />
                </div>

                {/* Card Body */}
                <div className="px-4 py-2.5 space-y-2 flex-1 flex flex-col justify-between">
                  <div className="grid grid-cols-2 gap-3">
                    <div>
                      <p className="font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#7a5c45]">
                        PHIẾU ĐANG MỞ
                      </p>
                      <p className="font-clarune-condensed font-bold text-[22px] leading-[26px] text-[#161a24] mt-0.5">
                        {agent.openTicketCount}
                      </p>
                    </div>
                    <div>
                      <p className="font-clarune-condensed font-semibold text-[11px] tracking-[0.72px] text-[#7a5c45]">
                        NGÀY TẠO
                      </p>
                      <p className="font-semibold text-[13px] text-[#161a24] mt-0.5">
                        <time dateTime={agent.createdAt}>{createdDate.format(new Date(agent.createdAt))}</time>
                      </p>
                    </div>
                  </div>

                  {agent.lockedUntil && (
                    <div className="flex items-center justify-between gap-2 text-[12px] text-[#8a5a00]">
                      <span>Nhập sai mật khẩu nhiều lần. Tự mở lúc {formatClock(agent.lockedUntil)}.</span>
                      <button type="button" aria-label={`${unlocking === agent.id ? 'Đang mở…' : 'Mở khóa'} ${agent.fullName} (${agent.email})`} disabled={!!unlocking}
                        onClick={() => void unlock(agent.id, agent.fullName)}
                        className="min-h-11 xl:min-h-8 shrink-0 rounded-md border border-[#1d3fa8] bg-white px-2.5 font-semibold text-[#1d3fa8] hover:bg-[#eef2fb] disabled:opacity-60">
                        {unlocking === agent.id ? 'Đang mở…' : 'Mở khóa'}
                      </button>
                    </div>
                  )}

                  {/* Status Stamp + Action */}
                  <div className="flex flex-wrap items-center justify-between gap-x-2">
                    <span
                      className={`inline-block border-2 px-2 py-0.5 rounded-[4px] font-clarune-condensed font-bold text-[12px] tracking-[0.8px] uppercase ${
                        agent.lockedUntil
                          ? 'border-[#8a5a00] bg-[#fff4db] text-[#8a5a00]'
                          : agent.enabled
                          ? 'border-[#1e7a4c] text-[#1e7a4c]'
                          : 'border-[#4f5a73] text-[#4f5a73]'
                      }`}
                    >
                      {agent.lockedUntil ? 'Tạm khóa' : agent.enabled ? 'Hoạt động' : 'Vô hiệu hóa'}
                    </span>

                    <button
                      type="button"
                      aria-label={`${agent.enabled ? 'Vô hiệu hóa' : 'Kích hoạt lại'} ${agent.fullName} (${agent.email})`}
                      onClick={() => {
                        setToggleError(null);
                        setNotice('');
                        setConfirmTarget({
                          id: agent.id,
                          name: agent.fullName,
                          currentlyEnabled: agent.enabled,
                        });
                      }}
                      className={`min-h-11 xl:min-h-8 text-[13px] font-semibold transition ${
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
          {activePageMeta.totalElements > 0 && (
            <Pagination
              page={activePageMeta}
              onChange={setPage}
              disabled={loading}
              unit="nhân viên"
              ariaLabel="Phân trang nhân viên"
            />
          )}
        </>
      )}

      {showCreateModal && (
        <dialog ref={createDialog} className={dialogClass} aria-labelledby="admin-create-title"
          onCancel={event => { event.preventDefault(); if (!submitting) closeCreate(); }}>
          <header className="flex items-center justify-between gap-2 border-b border-[#d5ddf0] pb-3">
            <div>
              <p className="font-clarune-condensed font-semibold text-xs text-[#7a5c45]">PHIẾU CẤP THẺ NHÂN VIÊN</p>
              <h2 id="admin-create-title" className="font-clarune-condensed font-bold text-2xl leading-tight">Thêm nhân viên hỗ trợ</h2>
            </div>
            <button type="button" aria-label="Đóng" disabled={submitting} onClick={closeCreate}
              className="grid size-11 shrink-0 place-items-center rounded-md text-[#4f5a73] hover:bg-[#eef2fb] disabled:opacity-60">
              <X size={18} />
            </button>
          </header>
          <form onSubmit={handleCreateSubmit} noValidate className="space-y-3" aria-busy={submitting}>
            <fieldset className="min-w-0 space-y-3" disabled={submitting}>
              <div className="space-y-1">
                <label htmlFor="admin-agent-name" className="block font-semibold text-sm">Họ và tên</label>
                <input id="admin-agent-name" type="text" value={newName} onChange={e => setNewName(e.target.value)}
                  placeholder="Ví dụ: Trần Quốc Bảo" className={fieldClass} required />
              </div>
              <div className="space-y-1">
                <label htmlFor="admin-agent-email" className="block font-semibold text-sm">Email</label>
                <input id="admin-agent-email" type="email" value={newEmail} onChange={e => setNewEmail(e.target.value)}
                  placeholder="Ví dụ: bao.tran@clarune.vn" className={fieldClass} required />
              </div>
              {isLiveAuth && <div className="space-y-1">
                <label htmlFor="admin-agent-password" className="block font-semibold text-sm">Mật khẩu khởi tạo</label>
                <div className="relative">
                  <input id="admin-agent-password" type={showPassword ? 'text' : 'password'} value={newPassword}
                    onChange={e => setNewPassword(e.target.value)} className={`${fieldClass} pr-11`}
                    autoComplete="new-password" aria-describedby="admin-password-hint" required />
                  <PasswordVisibilityButton visible={showPassword} onToggle={() => setShowPassword(prev => !prev)} />
                </div>
                <p id="admin-password-hint" className="text-xs text-[#4f5a73]">{passwordHint}. Có thể dùng cụm mật khẩu.</p>
              </div>}
            </fieldset>
            {createError && <p role="alert" className="rounded-md border border-[#f5c2ca] bg-[#fce9ec] p-3 text-sm text-[#9e1028]">{createError}</p>}
            <footer className="flex flex-wrap justify-end gap-2 border-t border-dashed border-[#afbde3] pt-3">
              <button type="button" disabled={submitting} onClick={closeCreate} className={cancelClass}>Hủy</button>
              <button type="submit" disabled={submitting} className={`${primaryClass} bg-[#1d3fa8] hover:bg-[#16338a]`}>
                {submitting ? 'Đang tạo…' : 'Tạo nhân viên'}
              </button>
            </footer>
          </form>
        </dialog>
      )}

      {confirmTarget && (
        <dialog ref={toggleDialog} className={dialogClass} aria-labelledby="admin-toggle-title" aria-describedby="admin-toggle-description"
          onCancel={event => { event.preventDefault(); if (!submitting) closeToggle(); }}>
          <p className="font-clarune-condensed font-semibold text-xs text-[#7a5c45]">PHIẾU XÁC NHẬN</p>
          <h2 id="admin-toggle-title" className="font-clarune-condensed font-bold text-2xl leading-tight">
            {confirmTarget.currentlyEnabled ? 'Vô hiệu hóa tài khoản?' : 'Kích hoạt lại tài khoản?'}
          </h2>
          <p id="admin-toggle-description" className="text-sm leading-relaxed text-[#4f5a73]">
            <strong>{confirmTarget.name}</strong>{confirmTarget.currentlyEnabled
              ? ' sẽ bị đăng xuất ngay và chỉ có thể đăng nhập sau khi tài khoản được kích hoạt lại.'
              : ' sẽ có thể đăng nhập và xử lý phiếu hỗ trợ trở lại.'}
          </p>
          {toggleError && <p role="alert" className="rounded-md border border-[#f5c2ca] bg-[#fce9ec] p-3 text-sm text-[#9e1028]">{toggleError}</p>}
          <footer className="flex flex-wrap justify-end gap-2 border-t border-dashed border-[#afbde3] pt-3">
            <button type="button" disabled={submitting} onClick={closeToggle} className={cancelClass}>Hủy</button>
            <button type="button" disabled={submitting} onClick={handleConfirmToggle}
              className={`${primaryClass} ${confirmTarget.currentlyEnabled ? 'bg-[#c8102e] hover:bg-[#a60d26]' : 'bg-[#1d3fa8] hover:bg-[#16338a]'}`}>
              {submitting ? 'Đang cập nhật…' : confirmTarget.currentlyEnabled ? 'Vô hiệu hóa' : 'Kích hoạt lại'}
            </button>
          </footer>
        </dialog>
      )}
    </main>
  );
};
