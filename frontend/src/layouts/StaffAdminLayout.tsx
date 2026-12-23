import React, { useState } from 'react';
import { NavLink, Outlet, Link, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  Film,
  Tags,
  Clapperboard,
  AlertTriangle,
  MessageSquareWarning,
  UserCog,
  LogOut,
  ExternalLink,
  PanelLeftClose,
  PanelLeftOpen,
} from 'lucide-react';
import { BrandLogo } from '../components/common/BrandLogo';
import { useAuthStore } from '../store/authStore';
import { AUTH_MODE, keycloakAuthService } from '../services/keycloakAuthService';
import { toast } from '../store/toastStore';

const STAFF_MENU = [
  { to: '/staff/dashboard', label: 'Tổng quan KPIs', icon: LayoutDashboard },
  { to: '/staff/customers', label: 'Quản lý Khách hàng', icon: Users },
  { to: '/staff/films', label: 'Quản lý Phim & Tập', icon: Film },
  { to: '/staff/taxonomies', label: 'Danh mục & Banner', icon: Tags },
  { to: '/staff/people', label: 'Diễn viên & Đạo diễn', icon: Clapperboard },
  { to: '/staff/issues', label: 'Báo lỗi phát phim', icon: AlertTriangle },
  { to: '/staff/moderation', label: 'Kiểm duyệt bình luận', icon: MessageSquareWarning },
  { to: '/staff/profile', label: 'Hồ sơ quản trị viên', icon: UserCog },
];

export const StaffAdminLayout: React.FC = () => {
  const [collapsed, setCollapsed] = useState(false);
  const { user, clearSession } = useAuthStore();
  const navigate = useNavigate();

  const handleLogout = () => {
    clearSession();
    toast.info('Đã đăng xuất khỏi cổng quản trị');
    if (AUTH_MODE === 'keycloak') {
      window.location.href = keycloakAuthService.getKeycloakLogoutUrl();
    } else {
      navigate('/phimhay');
    }
  };

  return (
    <div className="min-h-screen flex bg-[#191B24] text-white">
      {/* Persistent Staff Sidebar */}
      <aside
        className={`sticky top-0 h-screen flex flex-col bg-[#202330] border-r border-[#2E3346] transition-all duration-200 shrink-0 ${
          collapsed ? 'w-[76px]' : 'w-[264px]'
        }`}
      >
        <div className="h-16 px-4 flex items-center justify-between border-b border-[#2E3346]">
          {collapsed ? (
            <BrandLogo variant="icon-only" size="sm" to="/staff/dashboard" />
          ) : (
            <div className="flex items-center gap-2 min-w-0">
              <BrandLogo variant="compact" size="sm" to="/staff/dashboard" />
              <span className="rounded-md bg-[#38BDF8]/15 border border-[#38BDF8]/30 px-1.5 py-0.5 text-[10px] font-extrabold text-[#38BDF8]">
                STAFF
              </span>
            </div>
          )}
          <button
            onClick={() => setCollapsed(!collapsed)}
            className="rounded-lg p-1.5 text-[#9CA3AF] hover:bg-[#272B3B] hover:text-white transition cursor-pointer"
            title={collapsed ? 'Mở rộng menu' : 'Thu gọn menu'}
          >
            {collapsed ? <PanelLeftOpen className="w-4 h-4" /> : <PanelLeftClose className="w-4 h-4" />}
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto p-3 space-y-1">
          {STAFF_MENU.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
                  isActive
                    ? 'bg-[#F5C542]/14 text-[#F5C542] border-l-[3px] border-[#F5C542]'
                    : 'text-[#9CA3AF] hover:bg-[#272B3B] hover:text-white'
                }`
              }
              title={collapsed ? label : undefined}
            >
              <Icon className="w-4 h-4 shrink-0" />
              {!collapsed && <span className="truncate">{label}</span>}
            </NavLink>
          ))}
        </nav>

        <div className="p-3 border-t border-[#2E3346] space-y-1">
          <Link
            to="/phimhay"
            className="flex items-center gap-3 rounded-xl px-3 py-2 text-xs font-medium text-[#D1D5DB] hover:bg-[#272B3B] hover:text-[#F5C542] transition"
          >
            <ExternalLink className="w-4 h-4 shrink-0" />
            {!collapsed && <span>Xem trang công khai</span>}
          </Link>
          <button
            onClick={handleLogout}
            className="w-full flex items-center gap-3 rounded-xl px-3 py-2 text-xs font-medium text-[#EF4444] hover:bg-[#EF4444]/10 transition cursor-pointer"
          >
            <LogOut className="w-4 h-4 shrink-0" />
            {!collapsed && <span>Đăng xuất</span>}
          </button>
        </div>
      </aside>

      {/* Staff Content Area */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-16 bg-[#202330]/90 backdrop-blur border-b border-[#2E3346] px-6 flex items-center justify-between sticky top-0 z-30">
          <p className="text-sm font-semibold text-[#D1D5DB]">
            Cổng Quản Trị Vận Hành — <span className="text-[#F5C542]">Phim Bụi</span>
          </p>
          <div className="flex items-center gap-3">
            <div className="text-right hidden sm:block">
              <p className="text-sm font-semibold text-white">{user?.fullName}</p>
              <p className="text-[11px] text-[#38BDF8]">{user?.email}</p>
            </div>
            <Link
              to="/staff/profile"
              className="w-9 h-9 rounded-full bg-[#F5C542] text-[#191B24] font-bold text-sm flex items-center justify-center overflow-hidden border border-[#F5C542]"
            >
              {user?.avatarUrl ? (
                <img src={user.avatarUrl} alt={user.fullName} className="w-full h-full object-cover" />
              ) : (
                user?.firstName?.[0]?.toUpperCase() || 'S'
              )}
            </Link>
          </div>
        </header>

        <main className="flex-1 p-6 max-w-[1440px] w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
