import React, { useState } from 'react';
import { Camera, Save } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import { memberService } from '../../services/memberService';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const CustomerProfilePage: React.FC = () => {
  const { user, setUser } = useAuthStore();
  const [firstName, setFirstName] = useState(user?.firstName || '');
  const [lastName, setLastName] = useState(user?.lastName || '');
  const [gender, setGender] = useState(user?.gender || 'Nam');
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const updated = await memberService.updateProfile({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        gender,
      });
      setUser(updated);
      toast.success('Cập nhật thông tin tài khoản thành công!');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleAvatarChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 5 * 1024 * 1024) {
      toast.error('Ảnh đại diện tối đa 5 MB');
      return;
    }
    setUploading(true);
    try {
      const url = await memberService.uploadAvatar(file);
      if (user) setUser({ ...user, avatarUrl: url });
      toast.success('Đã cập nhật ảnh đại diện!');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-6 sm:p-8 space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-white">Thông tin tài khoản</h1>
        <p className="text-xs text-[#9CA3AF] mt-1">Quản lý hồ sơ hiển thị và ảnh đại diện của bạn trên Phim Bụi.</p>
      </div>

      {/* Avatar Section */}
      <div className="flex flex-col sm:flex-row items-center gap-5 pb-6 border-b border-[#2E3346]">
        <div className="relative">
          {user?.avatarUrl ? (
            <img
              src={user.avatarUrl}
              alt={user.fullName}
              className="w-24 h-24 rounded-full object-cover border-2 border-[#F5C542]"
            />
          ) : (
            <div className="w-24 h-24 rounded-full bg-[#F5C542] text-[#191B24] font-extrabold text-3xl flex items-center justify-center">
              {user?.firstName?.[0]?.toUpperCase() || 'T'}
            </div>
          )}
          <label className="absolute bottom-0 right-0 flex h-8 w-8 items-center justify-center rounded-full bg-[#F5C542] text-[#191B24] shadow-lg cursor-pointer hover:bg-[#E5B32E]">
            <Camera className="w-4 h-4" />
            <input type="file" accept="image/*" onChange={handleAvatarChange} className="hidden" disabled={uploading} />
          </label>
        </div>
        <div className="text-center sm:text-left">
          <p className="text-lg font-bold text-white">{user?.fullName}</p>
          <p className="text-xs text-[#9CA3AF]">{user?.email}</p>
          <p className="text-[11px] text-[#9CA3AF] mt-1">
            {uploading ? 'Đang tải ảnh lên Object Storage...' : 'Hỗ trợ JPG, PNG, WEBP (tối đa 5 MB)'}
          </p>
        </div>
      </div>

      <form onSubmit={handleSave} className="space-y-5 max-w-xl">
        <div>
          <label className="block text-xs font-medium text-[#9CA3AF] mb-1.5">Email định danh (Không thể chỉnh sửa)</label>
          <input
            type="email"
            disabled
            value={user?.email || ''}
            className="w-full rounded-xl bg-[#272B3B] border border-[#2E3346] px-4 py-2.5 text-sm text-[#9CA3AF] cursor-not-allowed"
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">Họ</label>
            <input
              type="text"
              required
              minLength={2}
              maxLength={50}
              value={lastName}
              onChange={(e) => setLastName(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-4 py-2.5 text-sm text-white outline-none"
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
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-4 py-2.5 text-sm text-white outline-none"
            />
          </div>
        </div>

        <div>
          <label className="block text-xs font-medium text-[#D1D5DB] mb-2">Giới tính</label>
          <div className="flex gap-3">
            {['Nam', 'Nữ', 'Khác'].map((g) => (
              <label
                key={g}
                className={`flex items-center gap-2 rounded-xl border px-4 py-2 text-sm cursor-pointer transition ${
                  gender === g
                    ? 'border-[#F5C542] bg-[#F5C542]/14 text-[#F5C542] font-semibold'
                    : 'border-[#2E3346] bg-[#191B24] text-[#D1D5DB]'
                }`}
              >
                <input
                  type="radio"
                  name="gender"
                  checked={gender === g}
                  onChange={() => setGender(g)}
                  className="accent-[#F5C542]"
                />
                {g}
              </label>
            ))}
          </div>
        </div>

        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center gap-2 rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] disabled:opacity-50 text-[#191B24] font-bold px-6 py-2.5 text-sm transition cursor-pointer"
        >
          <Save className="w-4 h-4" /> {saving ? 'Đang lưu...' : 'Lưu thay đổi'}
        </button>
      </form>
    </div>
  );
};
