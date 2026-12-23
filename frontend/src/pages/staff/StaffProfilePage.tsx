import React, { useState } from 'react';
import { Camera, KeyRound, Save, ShieldCheck } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import { staffService } from '../../services/staffService';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const StaffProfilePage: React.FC = () => {
  const { user, setUser } = useAuthStore();
  const [firstName, setFirstName] = useState(user?.firstName || '');
  const [lastName, setLastName] = useState(user?.lastName || '');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const updated = await staffService.updateStaffProfile({ firstName: firstName.trim(), lastName: lastName.trim() });
      setUser(updated);
      toast.success('Đã cập nhật hồ sơ Staff thành công!');
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleAvatar = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const url = await staffService.uploadStaffAvatar(file);
      if (user) setUser({ ...user, avatarUrl: url });
      toast.success('Cập nhật ảnh đại diện Staff thành công!');
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword !== confirmPassword) return toast.error('Mật khẩu xác nhận không khớp');
    try {
      const msg = await staffService.changeStaffPassword(currentPassword, newPassword);
      toast.success(msg);
      setCurrentPassword(''); setNewPassword(''); setConfirmPassword('');
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-5">
        <div className="flex items-center gap-4 border-b border-[#2E3346] pb-4">
          <div className="relative">
            <div className="w-16 h-16 rounded-full bg-[#F5C542] text-[#191B24] font-extrabold text-xl flex items-center justify-center overflow-hidden border-2 border-[#F5C542]">
              {user?.avatarUrl ? <img src={user.avatarUrl} alt={user.fullName} className="w-full h-full object-cover" /> : user?.firstName?.[0]}
            </div>
            <label className="absolute -bottom-1 -right-1 h-7 w-7 rounded-full bg-[#F5C542] text-[#191B24] flex items-center justify-center cursor-pointer">
              <Camera className="w-3.5 h-3.5" />
              <input type="file" accept="image/*" onChange={handleAvatar} className="hidden" />
            </label>
          </div>
          <div>
            <span className="inline-flex items-center gap-1 rounded-full bg-[#38BDF8]/15 text-[#38BDF8] px-2.5 py-0.5 text-[10px] font-bold">
              <ShieldCheck className="w-3 h-3" /> STAFF ROLE
            </span>
            <h2 className="text-lg font-bold text-white mt-1">{user?.fullName}</h2>
            <p className="text-xs text-[#9CA3AF]">{user?.email}</p>
          </div>
        </div>

        <form onSubmit={handleSaveProfile} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs text-[#D1D5DB] mb-1">Họ</label>
              <input required value={lastName} onChange={(e) => setLastName(e.target.value)}
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            </div>
            <div>
              <label className="block text-xs text-[#D1D5DB] mb-1">Tên</label>
              <input required value={firstName} onChange={(e) => setFirstName(e.target.value)}
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            </div>
          </div>
          <button type="submit" className="inline-flex items-center gap-2 rounded-xl bg-[#F5C542] text-[#191B24] font-bold px-5 py-2.5 text-xs cursor-pointer">
            <Save className="w-4 h-4" /> Lưu thay đổi
          </button>
        </form>
      </div>

      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-5">
        <h2 className="text-lg font-bold text-white flex items-center gap-2">
          <KeyRound className="w-5 h-5 text-[#F5C542]" /> Đổi mật khẩu quản trị viên
        </h2>
        <form onSubmit={handleChangePassword} className="space-y-4">
          <input type="password" required placeholder="Mật khẩu hiện tại" value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)}
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3.5 py-2.5 text-sm text-white" />
          <input type="password" required placeholder="Mật khẩu mới (8+ ký tự, Hoa, thường, số)" value={newPassword} onChange={(e) => setNewPassword(e.target.value)}
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3.5 py-2.5 text-sm text-white" />
          <input type="password" required placeholder="Xác nhận mật khẩu mới" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)}
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3.5 py-2.5 text-sm text-white" />
          <button type="submit" className="rounded-xl bg-[#F5C542] text-[#191B24] font-bold px-5 py-2.5 text-xs cursor-pointer">
            Cập nhật mật khẩu
          </button>
        </form>
      </div>
    </div>
  );
};
