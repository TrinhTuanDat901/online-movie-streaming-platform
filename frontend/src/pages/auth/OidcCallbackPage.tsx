import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { keycloakAuthService } from '../../services/keycloakAuthService';
import { useAuthStore } from '../../store/authStore';
import { toast } from '../../store/toastStore';

export const OidcCallbackPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { setSession } = useAuthStore();
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const code = searchParams.get('code');
    if (!code) {
      setError('Thiếu mã xác thực OIDC từ Keycloak');
      return;
    }
    (async () => {
      try {
        const { accessToken, refreshToken, returnUrl } = await keycloakAuthService.completeKeycloakCallback(code);
        localStorage.setItem('phimbui_access_token', accessToken);
        const profile = await keycloakAuthService.fetchMe();
        setSession(accessToken, refreshToken || null, profile);
        toast.success(`Đăng nhập thành công, chào ${profile.fullName}!`);
        navigate(profile.role === 'STAFF' ? '/staff/dashboard' : returnUrl, { replace: true });
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Xác thực OIDC thất bại');
      }
    })();
  }, [searchParams, navigate, setSession]);

  return (
    <div className="min-h-screen bg-[#191B24] flex items-center justify-center p-4 text-center">
      {error ? (
        <div className="rounded-2xl bg-[#202330] border border-[#EF4444]/40 p-6 max-w-md space-y-3">
          <h2 className="text-lg font-bold text-[#EF4444]">Lỗi xác thực Keycloak OIDC</h2>
          <p className="text-sm text-[#D1D5DB]">{error}</p>
          <button
            onClick={() => navigate('/phimhay')}
            className="rounded-xl bg-[#F5C542] text-[#191B24] font-semibold px-5 py-2 text-sm cursor-pointer"
          >
            Quay về trang chủ
          </button>
        </div>
      ) : (
        <div className="space-y-3">
          <div className="h-10 w-10 animate-spin rounded-full border-4 border-[#F5C542]/25 border-t-[#F5C542] mx-auto" />
          <p className="text-sm text-[#D1D5DB]">Đang hoàn tất đăng nhập bảo mật PKCE...</p>
        </div>
      )}
    </div>
  );
};
