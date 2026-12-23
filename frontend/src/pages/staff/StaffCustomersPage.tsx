import React, { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Search, UserPlus, Eye, Lock, Unlock, KeyRound, Pencil, X } from 'lucide-react';
import { staffService } from '../../services/staffService';
import { UserProfile } from '../../types';
import { formatDateTime, getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';

export const StaffCustomersPage: React.FC = () => {
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const pagination = useCursorPagination(true);

  const [detailId, setDetailId] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [editTarget, setEditTarget] = useState<UserProfile | null>(null);
  const [lockTarget, setLockTarget] = useState<UserProfile | null>(null);
  const [lockReason, setLockReason] = useState('');

  // Form states
  const [formFirst, setFormFirst] = useState('');
  const [formLast, setFormLast] = useState('');
  const [formEmail, setFormEmail] = useState('');
  const [formPass, setFormPass] = useState('');
  const [formGender, setFormGender] = useState('Nam');

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['staff-customers', keyword, statusFilter, pagination.cursor, pagination.direction],
    queryFn: () =>
      staffService.listCustomers({
        keyword,
        status: statusFilter,
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  });

  const { data: detail } = useQuery({
    queryKey: ['staff-customer-detail', detailId],
    queryFn: () => staffService.getCustomerDetail(detailId!),
    enabled: !!detailId,
  });

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await staffService.createCustomer({
        firstName: formFirst.trim(),
        lastName: formLast.trim(),
        email: formEmail.trim(),
        password: formPass,
        gender: formGender,
      });
      toast.success('Đã tạo tài khoản khách hàng mới và ghi Audit Log!');
      setCreateOpen(false);
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editTarget) return;
    try {
      await staffService.updateCustomer(editTarget.id, {
        firstName: formFirst.trim(),
        lastName: formLast.trim(),
        gender: formGender,
      });
      toast.success('Đã cập nhật hồ sơ khách hàng!');
      setEditTarget(null);
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleLockToggle = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!lockTarget) return;
    const nextStatus = lockTarget.accountStatus === 'LOCKED' ? 'ACTIVE' : 'LOCKED';
    try {
      const msg = await staffService.updateCustomerStatus(lockTarget.id, nextStatus, lockReason.trim());
      toast.success(msg);
      setLockTarget(null);
      setLockReason('');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleResetPassword = async (u: UserProfile) => {
    if (!confirm(`Gửi yêu cầu đặt lại mật khẩu cho ${u.email}?`)) return;
    try {
      const msg = await staffService.resetCustomerPassword(u.id);
      toast.success(msg);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-white">Quản lý Tài khoản Khách hàng</h1>
          <p className="text-xs text-[#9CA3AF] mt-1">Tìm kiếm, xem lịch sử hoạt động, đặt lại mật khẩu và khóa/mở khóa tài khoản tức thì.</p>
        </div>
        <button
          onClick={() => {
            setFormFirst(''); setFormLast(''); setFormEmail(''); setFormPass(''); setFormGender('Nam');
            setCreateOpen(true);
          }}
          className="inline-flex items-center gap-2 rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-4 py-2.5 text-xs cursor-pointer"
        >
          <UserPlus className="w-4 h-4" /> Tạo khách hàng mới
        </button>
      </div>

      {/* Filter Bar */}
      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-[240px]">
          <Search className="w-4 h-4 text-[#9CA3AF] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={keyword}
            onChange={(e) => { setKeyword(e.target.value); pagination.reset(); }}
            placeholder="Tìm theo email, họ tên hoặc UUID..."
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] pl-10 pr-4 py-2 text-sm text-white outline-none"
          />
        </div>
        <select
          value={statusFilter}
          onChange={(e) => { setStatusFilter(e.target.value); pagination.reset(); }}
          className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3.5 py-2 text-sm text-white outline-none focus:border-[#F5C542]"
        >
          <option value="">Tất cả trạng thái</option>
          <option value="ACTIVE">Đang hoạt động (ACTIVE)</option>
          <option value="LOCKED">Đã khóa (LOCKED)</option>
        </select>
      </div>

      {/* Directory Table */}
      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="bg-[#272B3B] text-[11px] uppercase text-[#9CA3AF]">
            <tr>
              <th className="px-4 py-3">Khách hàng</th>
              <th className="px-4 py-3">Email</th>
              <th className="px-4 py-3">Trạng thái</th>
              <th className="px-4 py-3">Bình luận</th>
              <th className="px-4 py-3">Ngày tạo</th>
              <th className="px-4 py-3 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#2E3346]">
            {isLoading ? (
              <tr><td colSpan={6} className="px-4 py-8 text-center text-[#9CA3AF]">Đang tải...</td></tr>
            ) : !data?.items.length ? (
              <tr><td colSpan={6} className="px-4 py-8 text-center text-[#9CA3AF]">Không tìm thấy khách hàng nào</td></tr>
            ) : (
              data.items.map((u) => (
                <tr key={u.id} className="hover:bg-[#272B3B]/50 transition">
                  <td className="px-4 py-3 font-semibold text-white">{u.fullName}</td>
                  <td className="px-4 py-3 text-[#D1D5DB]">{u.email}</td>
                  <td className="px-4 py-3">
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                        u.accountStatus === 'ACTIVE'
                          ? 'bg-[#22C55E]/15 text-[#22C55E]'
                          : 'bg-[#EF4444]/15 text-[#EF4444]'
                      }`}
                    >
                      {u.accountStatus}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    {u.isMuted ? (
                      <span className="rounded-full bg-[#F59E0B]/15 text-[#F59E0B] px-2.5 py-0.5 text-[11px] font-bold">
                        MUTED
                      </span>
                    ) : (
                      <span className="text-xs text-[#9CA3AF]">Bình thường</span>
                    )}
                  </td>
                  <td className="px-4 py-3 text-xs text-[#9CA3AF]">{formatDateTime(u.createdAt)}</td>
                  <td className="px-4 py-3">
                    <div className="flex items-center justify-end gap-1.5">
                      <button
                        onClick={() => setDetailId(u.id)}
                        className="p-1.5 rounded-lg bg-[#272B3B] hover:text-[#F5C542] text-[#D1D5DB] cursor-pointer"
                        title="Xem chi tiết"
                      >
                        <Eye className="w-4 h-4" />
                      </button>
                      <button
                        onClick={() => {
                          setEditTarget(u);
                          setFormFirst(u.firstName);
                          setFormLast(u.lastName);
                          setFormGender(u.gender || 'Nam');
                        }}
                        className="p-1.5 rounded-lg bg-[#272B3B] hover:text-[#F5C542] text-[#D1D5DB] cursor-pointer"
                        title="Chỉnh sửa"
                      >
                        <Pencil className="w-4 h-4" />
                      </button>
                      <button
                        onClick={() => handleResetPassword(u)}
                        className="p-1.5 rounded-lg bg-[#272B3B] hover:text-[#38BDF8] text-[#D1D5DB] cursor-pointer"
                        title="Đặt lại mật khẩu"
                      >
                        <KeyRound className="w-4 h-4" />
                      </button>
                      <button
                        onClick={() => { setLockTarget(u); setLockReason(''); }}
                        className={`p-1.5 rounded-lg bg-[#272B3B] cursor-pointer ${
                          u.accountStatus === 'LOCKED' ? 'text-[#22C55E]' : 'text-[#EF4444]'
                        }`}
                        title={u.accountStatus === 'LOCKED' ? 'Mở khóa tài khoản' : 'Khóa tài khoản'}
                      >
                        {u.accountStatus === 'LOCKED' ? <Unlock className="w-4 h-4" /> : <Lock className="w-4 h-4" />}
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <CursorPaginationBar
        pageNumber={pagination.pageNumber}
        hasPrevious={Boolean(data?.hasPrevious)}
        hasNext={Boolean(data?.hasNext)}
        isFetching={isFetching}
        itemCount={data?.items.length ?? 0}
        itemLabel="khách hàng"
        onPrev={() => pagination.goPrev(data?.prevCursor ?? null)}
        onNext={() => pagination.goNext(data?.nextCursor ?? null)}
      />

      {/* Customer Detail Modal */}
      {detailId && detail && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/75 p-4">
          <div className="w-full max-w-2xl rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-5 max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-[#2E3346] pb-3">
              <div>
                <h3 className="text-lg font-bold text-white">{detail.profile.fullName}</h3>
                <p className="text-xs text-[#9CA3AF]">{detail.profile.email} • Keycloak ID: {detail.profile.keycloakId}</p>
              </div>
              <button onClick={() => setDetailId(null)} className="text-[#9CA3AF] hover:text-white"><X className="w-5 h-5" /></button>
            </div>
            <div className="grid grid-cols-3 gap-3 text-center">
              <div className="rounded-xl bg-[#191B24] p-3">
                <p className="text-xl font-extrabold text-[#F5C542]">{detail.favoritesCount}</p>
                <p className="text-xs text-[#9CA3AF]">Yêu thích</p>
              </div>
              <div className="rounded-xl bg-[#191B24] p-3">
                <p className="text-xl font-extrabold text-[#38BDF8]">{detail.watchlistsCount}</p>
                <p className="text-xs text-[#9CA3AF]">Danh sách phát</p>
              </div>
              <div className="rounded-xl bg-[#191B24] p-3">
                <p className="text-xl font-extrabold text-[#22C55E]">{detail.commentsCount}</p>
                <p className="text-xs text-[#9CA3AF]">Bình luận</p>
              </div>
            </div>
            {detail.recentComments.length > 0 && (
              <div>
                <h4 className="text-xs font-bold uppercase text-[#9CA3AF] mb-2">Bình luận gần nhất</h4>
                <div className="space-y-2">
                  {detail.recentComments.map((c) => (
                    <div key={c.id} className="rounded-xl bg-[#191B24] p-3 text-xs">
                      <p className="font-semibold text-[#F5C542]">{c.filmTitle}</p>
                      <p className="text-[#D1D5DB] mt-0.5">{c.content}</p>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Create Customer Modal */}
      {createOpen && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/75 p-4">
          <form onSubmit={handleCreate} className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <h3 className="text-lg font-bold text-white">Tạo khách hàng mới</h3>
            <div className="grid grid-cols-2 gap-3">
              <input required minLength={2} placeholder="Họ" value={formLast} onChange={(e) => setFormLast(e.target.value)}
                className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
              <input required minLength={2} placeholder="Tên" value={formFirst} onChange={(e) => setFormFirst(e.target.value)}
                className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            </div>
            <input type="email" required placeholder="Email" value={formEmail} onChange={(e) => setFormEmail(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            <input type="password" required placeholder="Mật khẩu ban đầu (8+ ký tự, Hoa+thường+số)" value={formPass} onChange={(e) => setFormPass(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setCreateOpen(false)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB] cursor-pointer">Hủy</button>
              <button type="submit" className="rounded-xl bg-[#F5C542] text-[#191B24] font-bold px-5 py-2 text-xs cursor-pointer">Tạo tài khoản</button>
            </div>
          </form>
        </div>
      )}

      {/* Edit Customer Modal */}
      {editTarget && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/75 p-4">
          <form onSubmit={handleEdit} className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <h3 className="text-lg font-bold text-white">Chỉnh sửa hồ sơ — {editTarget.email}</h3>
            <div className="grid grid-cols-2 gap-3">
              <input required minLength={2} placeholder="Họ" value={formLast} onChange={(e) => setFormLast(e.target.value)}
                className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
              <input required minLength={2} placeholder="Tên" value={formFirst} onChange={(e) => setFormFirst(e.target.value)}
                className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            </div>
            <select value={formGender} onChange={(e) => setFormGender(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white">
              <option value="Nam">Nam</option>
              <option value="Nữ">Nữ</option>
              <option value="Khác">Khác</option>
            </select>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setEditTarget(null)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB] cursor-pointer">Hủy</button>
              <button type="submit" className="rounded-xl bg-[#F5C542] text-[#191B24] font-bold px-5 py-2 text-xs cursor-pointer">Lưu</button>
            </div>
          </form>
        </div>
      )}

      {/* Lock / Unlock Modal (Mandatory Reason BR-AA-05) */}
      {lockTarget && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/75 p-4">
          <form onSubmit={handleLockToggle} className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <h3 className="text-lg font-bold text-white">
              {lockTarget.accountStatus === 'LOCKED' ? 'Mở khóa tài khoản' : 'Khóa tài khoản & thu hồi phiên'}
            </h3>
            <p className="text-xs text-[#9CA3AF]">
              Khách hàng: <strong className="text-white">{lockTarget.fullName}</strong> ({lockTarget.email})
            </p>
            <div>
              <label className="block text-xs font-medium text-[#D1D5DB] mb-1.5">
                Lý do nghiệp vụ (bắt buộc 5–1.000 ký tự, ghi Audit Log) *
              </label>
              <textarea
                required
                minLength={5}
                maxLength={1000}
                rows={3}
                value={lockReason}
                onChange={(e) => setLockReason(e.target.value)}
                placeholder="Nhập lý do khóa/mở khóa tài khoản..."
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#EF4444] p-3 text-sm text-white outline-none"
              />
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setLockTarget(null)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB] cursor-pointer">Hủy</button>
              <button
                type="submit"
                className={`rounded-xl font-bold px-5 py-2 text-xs text-white cursor-pointer ${
                  lockTarget.accountStatus === 'LOCKED' ? 'bg-[#22C55E]' : 'bg-[#EF4444]'
                }`}
              >
                {lockTarget.accountStatus === 'LOCKED' ? 'Xác nhận Mở khóa' : 'Xác nhận Khóa ngay'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
