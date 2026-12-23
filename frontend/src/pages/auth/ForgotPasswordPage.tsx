import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Mail, CheckCircle2 } from 'lucide-react';
import { BrandLogo } from '../../components/common/BrandLogo';
import { keycloakAuthService } from '../../services/keycloakAuthService';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const ForgotPasswordPage: React.FC = () => {
  const [email, setEmail] = useState('');
  const [sentMessage, setSentMessage] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      const msg = await keycloakAuthService.forgotPassword(email.trim());
      setSentMessage(msg);
      toast.info('Yêu cầu khôi phục mật khẩu đã được tiếp nhận');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#191B24] flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-8 shadow-2xl space-y-6">
        <div className="flex flex-col items-center text-center">
          <BrandLogo variant="full" size="md" />
          <h1 className="mt-5 text-2xl font-extrabold text-white">Quên mật khẩu</h1>
          <p className="mt-1 text-xs text-[#9CA3AF]">
            Nhập email tài khoản để nhận liên kết đặt lại mật khẩu một lần qua Keycloak SMTP.
          </p>
        </div>

        {sentMessage ? (
          <div className="rounded-xl bg-[#38BDF8]/14 border border-[#38BDF8]/40 p-4 text-center space-y-3">
            <CheckCircle2 className="w-9 h-9 text-[#38BDF8] mx-auto" />
            <p className="text-xs text-[#D1D5DB] leading-relaxed">{sentMessage}</p>
            <Link to="/dang-nhap" className="inline-block text-xs font-bold text-[#F5C542] hover:underline">
              ← Quay lại đăng nhập
            </Link>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Email đăng ký</label>
              <div className="relative">
                <Mail className="w-4 h-4 text-[#9CA3AF] absolute left-3.5 top-1/2 -translate-y-1/2" />
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="name@example.com"
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] pl-10 pr-4 py-2.5 text-sm text-white outline-none"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold py-3 text-sm cursor-pointer"
            >
              {loading ? 'Đang gửi...' : 'Gửi liên kết đặt lại mật khẩu'}
            </button>

            <div className="text-center">
              <Link to="/dang-nhap" className="text-xs text-[#9CA3AF] hover:text-[#F5C542]">
                ← Quay lại đăng nhập
              </Link>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
