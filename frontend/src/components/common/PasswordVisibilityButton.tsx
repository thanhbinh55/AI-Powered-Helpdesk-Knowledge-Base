import { Eye, EyeOff } from 'lucide-react';

export function PasswordVisibilityButton({
  visible,
  onToggle,
  showLabel = 'Hiện mật khẩu',
  hideLabel = 'Ẩn mật khẩu',
}: {
  visible: boolean;
  onToggle: () => void;
  showLabel?: string;
  hideLabel?: string;
}) {
  return (
    <button
      type="button"
      onClick={onToggle}
      aria-label={visible ? hideLabel : showLabel}
      className="absolute right-0 top-0 grid h-11 w-11 place-items-center rounded-[6px] text-[#4f5a73] hover:text-[#161a24] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#1d3fa8]/40"
    >
      {visible ? <EyeOff aria-hidden="true" className="w-4 h-4" /> : <Eye aria-hidden="true" className="w-4 h-4" />}
    </button>
  );
}
