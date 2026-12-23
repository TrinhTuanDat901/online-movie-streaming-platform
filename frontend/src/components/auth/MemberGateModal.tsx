import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Lock, X } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import { AUTH_MODE, keycloakAuthService } from '../../services/keycloakAuthService';
import { BrandLogo } from '../common/BrandLogo';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const MemberGateModal: React.FC = () => {
  const { memberGateOpen, memberGateAction, returnUrl, closeMemberGate, setSession } = useAuthStore();
  const navigate = useNavigate();

  if (!memberGateOpen) return null;

  const handleLogin = () => {
    closeMemberGate();
    if (AUTH_MODE === 'keycloak') {
      keycloakAuthService.startKeycloakLogin(returnUrl || '/phimhay');
    } else {
      navigate(`/dang-nhap?redirect=${encodeURIComponent(returnUrl || '/phimhay')}`);
    }
  };

  const handleRegister = () => {
    closeMemberGate();
    navigate(`/dang-ky?redirect=${encodeURIComponent(returnUrl || '/phimhay')}`);
  };

  const handleGoogle = async () => {
    if (AUTH_MODE === 'keycloak') {
      closeMemberGate();
      keycloakAuthService.startKeycloakLogin(returnUrl || '/phimhay', 'google');
      return;
    }
    try {
      const res = await keycloakAuthService.loginWithGoogleLocal();
      setSession(res.accessToken, res.refreshToken, res.user);
      toast.success(`Chào mừng ${res.user.fullName} đã đăng nhập bằng Google!`);
      closeMemberGate();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div className="fixed inset-0 z-[90] flex items-center justify-center bg-[#0F1117]/80 backdrop-blur-sm p-4">
      <div className="relative w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 shadow-2xl overflow-hidden">
        <div className="pointer-events-none absolute -top-20 left-1/2 -translate-x-1/2 w-56 h-56 rounded-full bg-[#F5C542]/25 blur-3xl" />

        <button
          onClick={closeMemberGate}
          className="absolute right-4 top-4 z-20 rounded-lg p-1.5 text-[#9CA3AF] hover:bg-[#272B3B] hover:text-white transition cursor-pointer"
          aria-label="Đóng"
        >
          <X className="w-5 h-5" />
        </button>

        <div className="relative flex flex-col items-center text-center">
          <BrandLogo size="md" variant="full" />

          <div className="mt-5 mb-3 flex h-12 w-12 items-center justify-center rounded-full bg-[#F5C542]/15 border border-[#F5C542]/40 text-[#F5C542]">
            <Lock className="w-5 h-5" />
          </div>

          <h2 className="text-xl font-bold text-white">Tính năng dành cho Thành viên</h2>
          <p className="mt-2 text-sm text-[#9CA3AF] leading-relaxed">
            {memberGateAction
              ? `Vui lòng đăng nhập tài khoản Phim Bụi để ${memberGateAction}.`
              : 'Đăng nhập để lưu phim yêu thích, tạo danh sách xem riêng, đồng bộ lịch sử xem tiếp, đánh giá và bình luận cùng cộng đồng.'}
          </p>

          <div className="mt-6 w-full space-y-2.5">
            <button
              onClick={handleLogin}
              className="w-full rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-semibold py-2.5 transition cursor-pointer"
            >
              Đăng nhập
            </button>

            <button
              onClick={handleGoogle}
              className="w-full flex items-center justify-center gap-2.5 rounded-xl bg-white hover:bg-gray-100 text-[#191B24] font-semibold py-2.5 transition cursor-pointer"
            >
              <svg className="w-4 h-4" viewBox="0 0 24 24">
                <path fill="#4285F4" d="M23.745 12.27c0-.79-.07-1.54-.19-2.27h-11.3v4.51h6.47c-.29 1.48-1.14 2.73-2.4 3.58v3h3.86c2.26-2.09 3.56-5.17 3.56-8.82z"/>
                <path fill="#34A853" d="M12.255 24c3.24 0 5.95-1.08 7.93-2.91l-3.86-3c-1.08.72-2.45 1.16-4.07 1.16-3.13 0-5.78-2.11-6.73-4.96h-3.98v3.09C3.515 21.3 7.565 24 12.255 24z"/>
                <path fill="#FBBC05" d="M5.525 14.29c-.25-.72-.38-1.49-.38-2.29s.14-1.57.38-2.29V6.62h-3.98a11.86 11.86 0 000 10.76l3.98-3.09z"/>
                <path fill="#EA4335" d="M12.255 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C18.205 1.19 15.495 0 12.255 0c-4.69 0-8.74 2.7-10.71 6.62l3.98 3.09c.95-2.85 3.6-4.96 6.73-4.96z"/>
              </svg>
              Tiếp tục với Google
            </button>

            <button
              onClick={handleRegister}
              className="w-full rounded-xl bg-[#272B3B] hover:bg-[#31364A] border border-[#2E3346] text-white font-medium py-2.5 transition cursor-pointer"
            >
              Đăng ký tài khoản mới
            </button>

            <button
              onClick={closeMemberGate}
              className="w-full py-2 text-sm text-[#9CA3AF] hover:text-white transition cursor-pointer"
            >
              Để sau, tiếp tục xem phim
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
