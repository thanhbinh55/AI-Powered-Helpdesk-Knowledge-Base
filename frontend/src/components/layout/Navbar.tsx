import type { UserProfileDto } from '../../types/api';

interface NavbarProps {
  user: UserProfileDto;
  showProfile: boolean;
  onOpenRequests: () => void;
  onOpenProfile: () => void;
  onLogout: () => void;
}

export function Navbar({ user, showProfile, onOpenRequests, onOpenProfile, onLogout }: NavbarProps) {
  return (
    <header className="shell-bar shell-customer-bar">
      <span className="shell-brand">Clarune</span>
      <nav aria-label="Cổng khách hàng">
        <button aria-current={showProfile ? undefined : 'page'} onClick={onOpenRequests}>Yêu cầu của tôi</button>
        <button aria-current={showProfile ? 'page' : undefined} onClick={onOpenProfile}>Hồ sơ</button>
      </nav>
      <span className="shell-customer-name truncate" title={user.fullName}>{user.fullName}</span>
      <button onClick={onLogout}>Đăng xuất</button>
    </header>
  );
}
