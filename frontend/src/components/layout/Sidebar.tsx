import { useEffect, useRef, useState } from 'react';
import { BarChart3, BookOpen, CheckCircle2, Inbox, LogOut, Menu, MessageCircleQuestion, UserRound, Users, X } from 'lucide-react';
import type { UserProfileDto } from '../../types/api';
import { ShellBrand } from './ShellBrand';

export type NavTab = 'QUEUE' | 'MY_TICKETS' | 'QA' | 'KNOWLEDGE_BASE' | 'ADMIN_USERS' | 'ADMIN_ANALYTICS';

interface SidebarProps {
  user: UserProfileDto;
  currentTab: NavTab | null;
  onSelectTab: (tab: NavTab) => void;
  openTicketCount: number;
  assignedTicketCount: number;
  onOpenProfile: () => void;
  onLogout: () => void;
}

function Rail({ user, currentTab, onSelectTab, openTicketCount, assignedTicketCount, onOpenProfile, onLogout,
  onClose }: SidebarProps & { onClose?: () => void }) {
  const admin = user.role === 'ADMIN';
  const role = admin ? 'Quản trị viên' : 'Nhân viên';
  const items = [
    { tab: 'QUEUE', label: admin ? 'Phiếu tiếp nhận' : 'Phiếu chưa nhận', Icon: Inbox, count: openTicketCount },
    ...(!admin ? [{ tab: 'MY_TICKETS', label: 'Phiếu của tôi', Icon: CheckCircle2, count: assignedTicketCount } as const] : []),
    { tab: 'QA', label: 'Hỏi đáp', Icon: MessageCircleQuestion },
    { tab: 'KNOWLEDGE_BASE', label: 'Kho chính sách', Icon: BookOpen },
    ...(admin ? [{ tab: 'ADMIN_USERS', label: 'Nhân viên', Icon: Users } as const] : []),
    ...(admin ? [{ tab: 'ADMIN_ANALYTICS', label: 'Thống kê', Icon: BarChart3 } as const] : []),
  ] as const;

  function select(action: () => void) {
    onClose?.();
    action();
  }

  return (
    <aside className="shell-rail">
      <header className="shell-rail-heading">
        <ShellBrand compactAt="(min-width: 768px) and (max-width: 1279px)" />
        <span className="shell-label">Sổ tiếp nhận bảo hành</span>
        {onClose && <button className="shell-menu-button" autoFocus aria-label="Đóng menu" onClick={onClose}><X /></button>}
      </header>
      <nav className="shell-rail-nav" aria-label="Khu vực làm việc">
        {items.map(item => {
          const { tab, label, Icon } = item;
          return (
            <button key={tab} aria-label={label} title={label} aria-current={currentTab === tab ? 'page' : undefined}
              className="shell-rail-button" data-ticket={tab === 'QUEUE' || tab === 'MY_TICKETS' ? '' : undefined}
              onClick={() => select(() => onSelectTab(tab))}>
              <Icon />
              <span className="shell-rail-text">{label}</span>
              {'count' in item && <span className="shell-count">{item.count}</span>}
            </button>
          );
        })}
      </nav>
      <footer className="shell-rail-footer">
        <button className="shell-staff-card" aria-label={`Hồ sơ của ${user.fullName}`} title="Hồ sơ"
          aria-current={currentTab === null ? 'page' : undefined} onClick={() => select(onOpenProfile)}>
          <UserRound className="shell-profile-icon" />
          <span className="shell-card-details">
            <span className="shell-card-heading">
              <span className="shell-label">{admin ? 'Thẻ quản trị viên' : 'Thẻ nhân viên'}</span>
              <strong className="font-clarune-condensed">{user.fullName}</strong>
            </span>
            <span className="shell-card-fields">
              <span><span className="shell-label">Vai trò</span>{role}</span>
              <span><span className="shell-label">Hồ sơ</span>Xem</span>
            </span>
          </span>
        </button>
        <button className="shell-rail-button" aria-label="Đăng xuất" title="Đăng xuất" onClick={() => select(onLogout)}>
          <LogOut /><span className="shell-rail-text">Đăng xuất</span>
        </button>
      </footer>
    </aside>
  );
}

export function Sidebar(props: SidebarProps) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [menuOpen, setMenuOpen] = useState(false);
  const closeMenu = () => dialog.current?.close();

  useEffect(() => {
    const desktop = window.matchMedia('(min-width: 768px)');
    const closeOnResize = () => { if (desktop.matches) dialog.current?.close(); };
    desktop.addEventListener('change', closeOnResize);
    return () => desktop.removeEventListener('change', closeOnResize);
  }, []);

  return (
    <>
      <header className="shell-bar shell-staff-bar">
        <ShellBrand />
        <button className="shell-menu-button" aria-label="Mở menu" aria-haspopup="dialog" aria-expanded={menuOpen}
          aria-controls="staff-menu" onClick={() => { dialog.current?.showModal(); setMenuOpen(true); }}>
          <Menu />
        </button>
      </header>
      <div className="shell-desktop-rail"><Rail {...props} /></div>
      <dialog id="staff-menu" ref={dialog} className="shell-menu" aria-label="Menu Clarune"
        onClick={event => { if (event.target === event.currentTarget) closeMenu(); }}
        onKeyDown={event => {
          if (event.key !== 'Tab') return;
          const buttons = event.currentTarget.querySelectorAll('button');
          const first = buttons[0];
          const last = buttons[buttons.length - 1];
          if (document.activeElement !== (event.shiftKey ? first : last)) return;
          event.preventDefault();
          (event.shiftKey ? last : first).focus();
        }}
        onClose={() => setMenuOpen(false)}>
        <Rail {...props} onClose={closeMenu} />
      </dialog>
    </>
  );
}
