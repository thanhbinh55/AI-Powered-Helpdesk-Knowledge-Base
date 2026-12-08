import React from 'react';
import { Sparkles, Bell, LogOut, UserCircle2 } from 'lucide-react';
import { User } from '../../types';

interface NavbarProps {
  currentUser: User;
  onOpenProfile?: () => void;
  onLogout?: () => void;
}

export const Navbar: React.FC<NavbarProps> = ({
  currentUser,
  onOpenProfile,
  onLogout,
}) => {
  return (
    <header className="h-14 bg-white border-b border-slate-200 px-4 flex items-center justify-between select-none sticky top-0 z-30">
      {/* Brand Logo */}
      <div className="flex items-center space-x-3">
        <div className="flex items-center space-x-2.5">
          <img src={`${import.meta.env.BASE_URL}brand/clarune-mark.svg`} alt="" className="w-8 h-8" />
          <div>
            <div className="flex items-center space-x-1.5">
              <span className="font-bold text-slate-900 text-sm tracking-tight">Clarune</span>
              <span className="text-xs bg-helpdesk-100 text-helpdesk-700 px-1.5 py-0.2 rounded font-semibold flex items-center gap-1">
                <Sparkles className="w-3 h-3 text-helpdesk-600" /> AI-Ready
              </span>
            </div>
            <p className="text-[10px] text-slate-400 font-medium">HCMUS • Group 04</p>
          </div>
        </div>
      </div>

      {/* User Info & Actions */}
      <div className="flex items-center space-x-2">
        <button
          title="Thông báo hệ thống"
          className="p-1.5 text-slate-400 hover:text-slate-600 hover:bg-slate-100 rounded-full transition relative"
        >
          <Bell className="w-4 h-4" />
          <span className="absolute top-1 right-1 w-2 h-2 bg-blue-500 rounded-full ring-2 ring-white"></span>
        </button>

        <div className="h-6 w-px bg-slate-200"></div>

        <button
          type="button"
          onClick={onOpenProfile}
          title="Hồ sơ cá nhân & Đổi mật khẩu"
          className="flex items-center space-x-2 px-2 py-1 rounded-lg hover:bg-slate-100 transition text-left"
        >
          {currentUser.avatar ? (
            <img
              src={currentUser.avatar}
              alt={currentUser.name}
              className="w-7 h-7 rounded-full object-cover ring-1 ring-slate-300"
            />
          ) : (
            <UserCircle2 className="w-7 h-7 text-[#1d3fa8]" />
          )}
          <div className="hidden sm:block">
            <p className="text-xs font-semibold text-slate-800 leading-tight">{currentUser.name}</p>
            <p className="text-[10px] text-slate-500">{currentUser.email}</p>
          </div>
        </button>

        {onLogout && (
          <button
            type="button"
            onClick={onLogout}
            title="Đăng xuất"
            className="p-1.5 text-slate-500 hover:text-red-600 hover:bg-red-50 rounded-lg transition"
          >
            <LogOut className="w-4 h-4" />
          </button>
        )}
      </div>
    </header>
  );
};
