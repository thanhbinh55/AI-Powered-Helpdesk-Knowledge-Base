import type { UserProfileDto } from '../../types/api';
import { ShellBrand } from './ShellBrand';

interface NavbarProps {
  user: UserProfileDto;
  current: 'REQUESTS' | 'QA' | 'PROFILE';
  onOpenRequests: () => void;
  onOpenQa: () => void;
  onOpenProfile: () => void;
  onLogout: () => void;
}

export function Navbar({ user, current, onOpenRequests, onOpenQa, onOpenProfile, onLogout }: NavbarProps) {
  return (
    <header className="shell-bar shell-customer-bar">
      <ShellBrand compactAt="(max-width: 479px)" />
      <nav aria-label="Cổng khách hàng">
        <button aria-current={current === 'REQUESTS' ? 'page' : undefined} onClick={onOpenRequests}>Yêu cầu<span className="shell-wide-only"> của tôi</span></button>
        <button aria-current={current === 'QA' ? 'page' : undefined} onClick={onOpenQa}>Hỏi đáp</button>
        <button aria-current={current === 'PROFILE' ? 'page' : undefined} onClick={onOpenProfile}>Hồ sơ</button>
      </nav>
      <span className="shell-customer-name truncate" title={user.fullName}>{user.fullName}</span>
      <button onClick={onLogout}>Đăng xuất</button>
    </header>
  );
}
