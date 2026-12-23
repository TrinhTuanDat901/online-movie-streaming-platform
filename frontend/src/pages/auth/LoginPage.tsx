import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Eye, EyeOff, AlertCircle, ShieldCheck, User } from 'lucide-react';
import { BrandLogo } from '../../components/common/BrandLogo';
import { AUTH_MODE, keycloakAuthService } from '../../services/keycloakAuthService';
import { useAuthStore } from '../../store/authStore';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const LoginPage: React.FC = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPass, setShowPass] = useState(false);
  const [remember, setRemember] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const [searchParams] = useSearchParams();
  const redirectUrl = searchParams.get('redirect') || '/phimhay';
  const navigate = useNavigate();
  const { setSession } = useAuthStore();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (AUTH_MODE === 'keycloak') {
      keycloakAuthService.startKeycloakLogin(redirectUrl);
      return;
    }
    setLoading(true);
    try {
      const res = await keycloakAuthService.loginLocal(email.trim(), password);
      setSession(res.accessToken, res.refreshToken, res.user);
      toast.success(`Chào mừng trở lại, ${res.user.fullName}!`);
      if (res.user.role === 'STAFF') {
        navigate('/staff/dashboard', { replace: true });
      } else {
        navigate(redirectUrl, { replace: true });
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Email hoặc mật khẩu không đúng'));
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleLogin = async () => {
    if (AUTH_MODE === 'keycloak') {
      keycloakAuthService.startKeycloakLogin(redirectUrl, 'google');
      return;
    }
    setLoading(true);
    try {
      const res = await keycloakAuthService.loginWithGoogleLocal();
      setSession(res.accessToken, res.refreshToken, res.user);
      toast.success(`Đăng nhập Google thành công (${res.user.email})`);
      navigate(redirectUrl, { replace: true });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = (demoEmail: string, demoPass: string) => {
    setEmail(demoEmail);
    setPassword(demoPass);
    setError(null);
  };

  return (
    <div className="min-h-screen bg-[#191B24] flex items-center justify-center px-4 py-12 relative overflow-hidden">
      <div className="pointer-events-none absolute top-0 left-1/2 -translate-x-1/2 w-[540px] h-[320px] rounded-full bg-[#F5C542]/15 blur-3xl" />

      <div className="relative w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-7 sm:p-8 shadow-2xl space-y-6">
        <div className="flex flex-col items-center text-center">
          <BrandLogo variant="full" size="md" />
          <h1 className="mt-5 text-2xl font-extrabold text-white">Đăng nhập</h1>
          <p className="mt-1 text-xs text-[#9CA3AF]">
            Chưa có tài khoản?{' '}
            <Link to="/dang-ky" className="text-[#F5C542] font-semibold hover:underline">
              Đăng ký ngay
            </Link>
          </p>
        </div>

        {error && (
          <div className="flex items-start gap-2.5 rounded-xl bg-[#EF4444]/14 border border-[#EF4444]/50 p-3 text-xs text-[#FCA5A5]">
            <AlertCircle className="w-4 h-4 text-[#EF4444] shrink-0 mt-0.5" />
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Địa chỉ Email</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@example.com"
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-4 py-2.5 text-sm text-white placeholder-[#9CA3AF] outline-none"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Mật khẩu</label>
            <div className="relative">
              <input
                type={showPass ? 'text' : 'password'}
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-4 py-2.5 pr-11 text-sm text-white placeholder-[#9CA3AF] outline-none"
              />
              <button
                type="button"
                onClick={() => setShowPass(!showPass)}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-[#9CA3AF] hover:text-white cursor-pointer"
              >
                {showPass ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>
          </div>

          <div className="flex items-center justify-between text-xs">
            <label className="flex items-center gap-2 text-[#D1D5DB] cursor-pointer">
              <input
                type="checkbox"
                checked={remember}
                onChange={(e) => setRemember(e.target.checked)}
                className="accent-[#F5C542]"
              />
              Ghi nhớ đăng nhập
            </label>
            <Link to="/quen-mat-khau" className="text-[#F5C542] hover:underline font-medium">
              Quên mật khẩu?
            </Link>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] disabled:opacity-50 text-[#191B24] font-bold py-3 text-sm transition cursor-pointer"
          >
            {loading ? 'Đang xác thực...' : 'Đăng nhập'}
          </button>
        </form>

        <div className="relative flex items-center">
          <div className="flex-1 border-t border-[#2E3346]" />
          <span className="px-3 text-xs text-[#9CA3AF]">Hoặc</span>
          <div className="flex-1 border-t border-[#2E3346]" />
        </div>

        <button
          type="button"
          onClick={handleGoogleLogin}
          disabled={loading}
          className="w-full flex items-center justify-center gap-2.5 rounded-xl bg-white hover:bg-gray-100 text-[#191B24] font-semibold py-2.5 text-sm transition cursor-pointer"
        >
          <svg className="w-4 h-4" viewBox="0 0 24 24">
            <path fill="#4285F4" d="M23.745 12.27c0-.79-.07-1.54-.19-2.27h-11.3v4.51h6.47c-.29 1.48-1.14 2.73-2.4 3.58v3h3.86c2.26-2.09 3.56-5.17 3.56-8.82z"/>
            <path fill="#34A853" d="M12.255 24c3.24 0 5.95-1.08 7.93-2.91l-3.86-3c-1.08.72-2.45 1.16-4.07 1.16-3.13 0-5.78-2.11-6.73-4.96h-3.98v3.09C3.515 21.3 7.565 24 12.255 24z"/>
            <path fill="#FBBC05" d="M5.525 14.29c-.25-.72-.38-1.49-.38-2.29s.14-1.57.38-2.29V6.62h-3.98a11.86 11.86 0 000 10.76l3.98-3.09z"/>
            <path fill="#EA4335" d="M12.255 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C18.205 1.19 15.495 0 12.255 0c-4.69 0-8.74 2.7-10.71 6.62l3.98 3.09c.95-2.85 3.6-4.96 6.73-4.96z"/>
          </svg>
          Tiếp tục với Google
        </button>

        {/* Quick Demo Credentials helper (Local Mode) */}
        {AUTH_MODE === 'local' && (
          <div className="rounded-xl bg-[#191B24] border border-[#2E3346] p-3.5 space-y-2">
            <p className="text-[11px] font-semibold text-[#9CA3AF] uppercase">Tài khoản trải nghiệm nhanh (Local RS256):</p>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => fillDemo('customer@phimbui.vn', 'Customer@123')}
                className="flex items-center justify-center gap-1.5 rounded-lg bg-[#272B3B] hover:border-[#F5C542] border border-[#2E3346] py-2 text-xs text-white cursor-pointer"
              >
                <User className="w-3.5 h-3.5 text-[#F5C542]" /> Thành viên
              </button>
              <button
                type="button"
                onClick={() => fillDemo('staff@phimbui.vn', 'Staff@123')}
                className="flex items-center justify-center gap-1.5 rounded-lg bg-[#272B3B] hover:border-[#38BDF8] border border-[#2E3346] py-2 text-xs text-white cursor-pointer"
              >
                <ShieldCheck className="w-3.5 h-3.5 text-[#38BDF8]" /> Quản trị (Staff)
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
