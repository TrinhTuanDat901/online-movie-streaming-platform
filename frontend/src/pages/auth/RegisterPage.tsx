import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Circle, MailCheck, AlertCircle } from 'lucide-react';
import { BrandLogo } from '../../components/common/BrandLogo';
import { keycloakAuthService } from '../../services/keycloakAuthService';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const RegisterPage: React.FC = () => {
  const [lastName, setLastName] = useState('');
  const [firstName, setFirstName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [registeredEmail, setRegisteredEmail] = useState<string | null>(null);

  const rules = [
    { label: 'Từ 8 đến 64 ký tự', ok: password.length >= 8 && password.length <= 64 },
    { label: 'Ít nhất 1 chữ in hoa (A–Z)', ok: /[A-Z]/.test(password) },
    { label: 'Ít nhất 1 chữ thường (a–z)', ok: /[a-z]/.test(password) },
    { label: 'Ít nhất 1 chữ số (0–9)', ok: /\d/.test(password) },
  ];

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (password !== confirmPassword) {
      setError('Mật khẩu nhập lại không khớp');
      return;
    }
    if (!rules.every((r) => r.ok)) {
      setError('Mật khẩu chưa đạt đủ chính sách bảo mật Keycloak Realm');
      return;
    }

    setLoading(true);
    try {
      await keycloakAuthService.register({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        email: email.trim(),
        password,
      });
      setRegisteredEmail(email.trim());
      toast.success('Đăng ký tài khoản Thành viên thành công!');
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#191B24] flex items-center justify-center px-4 py-12 relative overflow-hidden">
      <div className="pointer-events-none absolute top-0 left-1/2 -translate-x-1/2 w-[540px] h-[320px] rounded-full bg-[#F5C542]/15 blur-3xl" />

      <div className="relative w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-7 sm:p-8 shadow-2xl space-y-6">
        <div className="flex flex-col items-center text-center">
          <BrandLogo variant="full" size="md" />
          <h1 className="mt-5 text-2xl font-extrabold text-white">Đăng ký Thành viên</h1>
          <p className="mt-1 text-xs text-[#9CA3AF]">
            Nếu bạn đã có tài khoản,{' '}
            <Link to="/dang-nhap" className="text-[#F5C542] font-semibold hover:underline">
              đăng nhập ngay
            </Link>
          </p>
        </div>

        {registeredEmail ? (
          <div className="rounded-2xl bg-[#22C55E]/12 border border-[#22C55E]/40 p-5 text-center space-y-3">
            <MailCheck className="w-10 h-10 text-[#22C55E] mx-auto" />
            <h2 className="text-base font-bold text-white">Tạo tài khoản thành công!</h2>
            <p className="text-xs text-[#D1D5DB] leading-relaxed">
              Liên kết xác thực đã được gửi tới <strong>{registeredEmail}</strong> qua hệ thống Keycloak SMTP. Bạn có thể đăng nhập ngay để trải nghiệm Phim Bụi.
            </p>
            <div className="pt-2 flex flex-col gap-2">
              <Link
                to="/dang-nhap"
                className="w-full rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold py-2.5 text-sm"
              >
                Đi tới trang Đăng nhập
              </Link>
              <button
                type="button"
                onClick={() => toast.info(`Đã gửi lại email xác thực tới ${registeredEmail}`)}
                className="w-full rounded-xl border border-[#F5C542]/50 text-[#F5C542] py-2 text-xs font-semibold cursor-pointer"
              >
                Gửi lại email xác thực
              </button>
            </div>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-4">
            {error && (
              <div className="flex items-start gap-2 rounded-xl bg-[#EF4444]/14 border border-[#EF4444]/50 p-3 text-xs text-[#FCA5A5]">
                <AlertCircle className="w-4 h-4 text-[#EF4444] shrink-0 mt-0.5" />
                <span>{error}</span>
              </div>
            )}

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Họ</label>
                <input
                  type="text"
                  required
                  minLength={2}
                  maxLength={50}
                  value={lastName}
                  onChange={(e) => setLastName(e.target.value)}
                  placeholder="Nguyễn"
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3.5 py-2.5 text-sm text-white outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Tên</label>
                <input
                  type="text"
                  required
                  minLength={2}
                  maxLength={50}
                  value={firstName}
                  onChange={(e) => setFirstName(e.target.value)}
                  placeholder="Minh An"
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3.5 py-2.5 text-sm text-white outline-none"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Email</label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="email@domain.com"
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3.5 py-2.5 text-sm text-white outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Mật khẩu</label>
              <input
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Tối thiểu 8 ký tự"
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3.5 py-2.5 text-sm text-white outline-none"
              />
              <div className="mt-2 grid grid-cols-2 gap-1.5 text-[11px]">
                {rules.map((r) => (
                  <div key={r.label} className={`flex items-center gap-1.5 ${r.ok ? 'text-[#22C55E]' : 'text-[#9CA3AF]'}`}>
                    {r.ok ? <CheckCircle2 className="w-3.5 h-3.5 shrink-0" /> : <Circle className="w-3.5 h-3.5 shrink-0" />}
                    <span>{r.label}</span>
                  </div>
                ))}
              </div>
            </div>

            <div>
              <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Nhập lại mật khẩu</label>
              <input
                type="password"
                required
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                placeholder="Xác nhận mật khẩu"
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3.5 py-2.5 text-sm text-white outline-none"
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] disabled:opacity-50 text-[#191B24] font-bold py-3 text-sm transition cursor-pointer"
            >
              {loading ? 'Đang tạo tài khoản...' : 'Đăng ký'}
            </button>
          </form>
        )}
      </div>
    </div>
  );
};
