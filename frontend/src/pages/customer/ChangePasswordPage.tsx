import React, { useState } from 'react';
import { CheckCircle2, Circle, Info, KeyRound } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import { memberService } from '../../services/memberService';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const ChangePasswordPage: React.FC = () => {
  const { user } = useAuthStore();
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [loading, setLoading] = useState(false);

  const isGoogleOnly = user?.keycloakId?.startsWith('google-');

  const rules = [
    { label: 'Từ 8 đến 64 ký tự', ok: newPassword.length >= 8 && newPassword.length <= 64 },
    { label: 'Ít nhất 1 chữ hoa (A–Z)', ok: /[A-Z]/.test(newPassword) },
    { label: 'Ít nhất 1 chữ thường (a–z)', ok: /[a-z]/.test(newPassword) },
    { label: 'Ít nhất 1 chữ số (0–9)', ok: /\d/.test(newPassword) },
  ];

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword !== confirmPassword) {
      toast.error('Mật khẩu xác nhận không khớp');
      return;
    }
    if (!rules.every((r) => r.ok)) {
      toast.error('Mật khẩu mới chưa đáp ứng chính sách bảo mật');
      return;
    }
    setLoading(true);
    try {
      const msg = await memberService.changePassword(currentPassword, newPassword);
      toast.success(msg);
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-6 sm:p-8 space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-white flex items-center gap-2">
          <KeyRound className="w-6 h-6 text-[#F5C542]" /> Đổi mật khẩu
        </h1>
        <p className="text-xs text-[#9CA3AF] mt-1">
          Mật khẩu được quản lý và mã hóa an toàn thông qua hệ thống định danh Keycloak IAM.
        </p>
      </div>

      {isGoogleOnly && (
        <div className="flex items-start gap-3 rounded-xl bg-[#38BDF8]/14 border border-[#38BDF8]/40 p-4 text-xs text-[#D1D5DB]">
          <Info className="w-5 h-5 text-[#38BDF8] shrink-0" />
          <p>
            Tài khoản của bạn được tạo thông qua <strong>Google OAuth2</strong>. Thông tin đăng nhập hiện do Google quản lý trực tiếp trừ khi bạn liên kết mật khẩu cục bộ trong Keycloak Account Console.
          </p>
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4 max-w-md">
        <div>
          <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Mật khẩu hiện tại</label>
          <input
            type="password"
            required
            value={currentPassword}
            onChange={(e) => setCurrentPassword(e.target.value)}
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-4 py-2.5 text-sm text-white outline-none"
          />
        </div>

        <div>
          <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Mật khẩu mới</label>
          <input
            type="password"
            required
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-4 py-2.5 text-sm text-white outline-none"
          />
          <div className="mt-2 grid grid-cols-2 gap-1.5 text-[11px]">
            {rules.map((r) => (
              <div key={r.label} className={`flex items-center gap-1.5 ${r.ok ? 'text-[#22C55E]' : 'text-[#9CA3AF]'}`}>
                {r.ok ? <CheckCircle2 className="w-3.5 h-3.5" /> : <Circle className="w-3.5 h-3.5" />}
                <span>{r.label}</span>
              </div>
            ))}
          </div>
        </div>

        <div>
          <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Xác nhận mật khẩu mới</label>
          <input
            type="password"
            required
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-4 py-2.5 text-sm text-white outline-none"
          />
        </div>

        <button
          type="submit"
          disabled={loading}
          className="rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] disabled:opacity-50 text-[#191B24] font-bold px-6 py-2.5 text-sm cursor-pointer"
        >
          {loading ? 'Đang cập nhật...' : 'Cập nhật mật khẩu'}
        </button>
      </form>
    </div>
  );
};
