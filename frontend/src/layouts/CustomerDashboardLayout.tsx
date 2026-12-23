import React from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { User, KeyRound, Heart, ListVideo, History, LogOut } from 'lucide-react';
import { Header } from '../components/common/Header';
import { Footer } from '../components/common/Footer';
import { useAuthStore } from '../store/authStore';
import { AUTH_MODE, keycloakAuthService } from '../services/keycloakAuthService';
import { toast } from '../store/toastStore';

const MENU = [
  { to: '/tai-khoan', label: 'Tài khoản', icon: User, end: true },
  { to: '/tai-khoan/doi-mat-khau', label: 'Đổi mật khẩu', icon: KeyRound },
  { to: '/tai-khoan/yeu-thich', label: 'Phim yêu thích', icon: Heart },
  { to: '/tai-khoan/danh-sach', label: 'Danh sách phát', icon: ListVideo },
  { to: '/tai-khoan/xem-tiep', label: 'Xem tiếp', icon: History },
];

export const CustomerDashboardLayout: React.FC = () => {
  const { user, clearSession } = useAuthStore();
  const navigate = useNavigate();

  const handleLogout = () => {
    clearSession();
    toast.info('Đã đăng xuất');
    if (AUTH_MODE === 'keycloak') {
      window.location.href = keycloakAuthService.getKeycloakLogoutUrl();
    } else {
      navigate('/phimhay');
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#191B24] text-white">
      <Header />
      <div className="flex-1 pt-[92px] mx-auto w-full max-w-[1360px] px-4 lg:px-8">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-6">
          {/* Persistent Customer Sidebar */}
          <aside className="md:col-span-4 lg:col-span-3">
            <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 sticky top-[88px]">
              <div className="flex items-center gap-3 pb-4 mb-3 border-b border-[#2E3346]">
                {user?.avatarUrl ? (
                  <img
                    src={user.avatarUrl}
                    alt={user.fullName}
                    className="w-12 h-12 rounded-full object-cover border-2 border-[#F5C542]"
                  />
                ) : (
                  <div className="w-12 h-12 rounded-full bg-[#F5C542] text-[#191B24] font-extrabold text-lg flex items-center justify-center">
                    {user?.firstName?.[0]?.toUpperCase() || 'T'}
                  </div>
                )}
                <div className="min-w-0">
                  <p className="font-bold text-white truncate">{user?.fullName}</p>
                  <p className="text-xs text-[#9CA3AF] truncate">{user?.email}</p>
                </div>
              </div>

              <nav className="space-y-1">
                {MENU.map(({ to, label, icon: Icon, end }) => (
                  <NavLink
                    key={to}
                    to={to}
                    end={end}
                    className={({ isActive }) =>
                      `flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                        isActive
                          ? 'bg-[#F5C542]/14 text-[#F5C542] border-l-[3px] border-[#F5C542]'
                          : 'text-[#9CA3AF] hover:bg-[#272B3B] hover:text-white'
                      }`
                    }
                  >
                    <Icon className="w-4 h-4" />
                    <span>{label}</span>
                  </NavLink>
                ))}

                <button
                  onClick={handleLogout}
                  className="w-full flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium text-[#EF4444] hover:bg-[#EF4444]/10 transition cursor-pointer mt-2"
                >
                  <LogOut className="w-4 h-4" />
                  <span>Đăng xuất</span>
                </button>
              </nav>
            </div>
          </aside>

          {/* Main Dashboard View */}
          <main className="md:col-span-8 lg:col-span-9 min-w-0">
            <Outlet />
          </main>
        </div>
      </div>
      <Footer />
    </div>
  );
};
