import React, { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Check, AlertTriangle, EyeOff, RotateCcw, VolumeX, Search } from 'lucide-react';
import { staffService } from '../../services/staffService';
import { CommentModerationItem } from '../../types';
import { formatCommentStatus, formatDateTime, getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';

export const StaffModerationPage: React.FC = () => {
  const [statusFilter, setStatusFilter] = useState<string>('FLAGGED');
  const [keyword, setKeyword] = useState('');
  const pagination = useCursorPagination(true);

  const [reasonModal, setReasonModal] = useState<{ item: CommentModerationItem; action: 'HIDE' | 'DELETE' | 'RESTORE' } | null>(null);
  const [reason, setReason] = useState('');
  const [removeRating, setRemoveRating] = useState(false);

  const [muteTarget, setMuteTarget] = useState<CommentModerationItem | null>(null);
  const [muteDays, setMuteDays] = useState(7);
  const [muteReason, setMuteReason] = useState('');

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['staff-moderation', statusFilter, keyword, pagination.cursor, pagination.direction],
    queryFn: () =>
      staffService.listModerationComments({
        status: statusFilter,
        keyword,
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  });

  const handleQuickAction = async (id: string, action: 'APPROVE' | 'MARK_SPOILER') => {
    try {
      await staffService.moderateComment(id, action, action === 'APPROVE' ? 'Duyệt bình luận hợp lệ' : 'Gắn thẻ Spoiler');
      toast.success(action === 'APPROVE' ? 'Đã duyệt bình luận' : 'Đã gắn cảnh báo Spoiler');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleReasonSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!reasonModal) return;
    try {
      await staffService.moderateComment(reasonModal.item.id, reasonModal.action, reason.trim(), removeRating);
      toast.success('Đã thực hiện kiểm duyệt và lưu Audit Log!');
      setReasonModal(null);
      setReason('');
      setRemoveRating(false);
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleMuteSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!muteTarget) return;
    try {
      const until = new Date(Date.now() + muteDays * 86400_000).toISOString().slice(0, 19);
      const msg = await staffService.muteCustomer(muteTarget.authorId, {
        mutedUntil: muteTarget.authorIsMuted ? undefined : until,
        unmute: muteTarget.authorIsMuted,
        reason: muteReason.trim(),
      });
      toast.success(msg);
      setMuteTarget(null);
      setMuteReason('');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-white">Kiểm duyệt Bình luận & Cộng đồng</h1>
        <p className="text-xs text-[#9CA3AF] mt-1">Xử lý bình luận bị báo cáo, gắn cờ Spoiler, ẩn/khôi phục bình luận và tạm hạn chế bình luận (BR-CR-05).</p>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap gap-2">
          {[
            { v: 'FLAGGED', l: 'Bị báo cáo (FLAGGED)' },
            { v: 'PUBLISHED', l: 'Đang hiển thị' },
            { v: 'HIDDEN', l: 'Đã ẩn' },
            { v: 'DELETED', l: 'Đã xóa' },
            { v: '', l: 'Tất cả' },
          ].map((t) => (
            <button
              key={t.v}
              onClick={() => { setStatusFilter(t.v); pagination.reset(); }}
              className={`rounded-xl px-3.5 py-2 text-xs font-bold cursor-pointer ${
                statusFilter === t.v ? 'bg-[#F5C542] text-[#191B24]' : 'bg-[#202330] border border-[#2E3346] text-[#D1D5DB]'
              }`}
            >
              {t.l}
            </button>
          ))}
        </div>

        <div className="relative w-64">
          <Search className="w-4 h-4 text-[#9CA3AF] absolute left-3 top-1/2 -translate-y-1/2" />
          <input value={keyword} onChange={(e) => { setKeyword(e.target.value); pagination.reset(); }} placeholder="Lọc phim / email / nội dung..."
            className="w-full rounded-xl bg-[#202330] border border-[#2E3346] pl-9 pr-3 py-2 text-xs text-white outline-none focus:border-[#F5C542]" />
        </div>
      </div>

      <div className="space-y-3">
        {isLoading ? (
          <div className="py-12 text-center text-sm text-[#9CA3AF]">Đang tải hàng đợi kiểm duyệt...</div>
        ) : !data?.items.length ? (
          <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-14 text-center text-sm text-[#9CA3AF]">
            Không có bình luận nào trong mục này.
          </div>
        ) : (
          data.items.map((c) => (
            <div key={c.id} className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap items-center gap-2 text-xs">
                  <span className={`rounded-full px-2.5 py-0.5 font-bold ${
                    c.status === 'FLAGGED' ? 'bg-[#F59E0B]/15 text-[#F59E0B]'
                      : c.status === 'PUBLISHED' ? 'bg-[#22C55E]/15 text-[#22C55E]'
                      : c.status === 'HIDDEN' ? 'bg-[#9CA3AF]/15 text-[#9CA3AF]'
                      : 'bg-[#EF4444]/15 text-[#EF4444]'
                  }`}>
                    {formatCommentStatus(c.status)}
                  </span>
                  <span className="font-bold text-white">{c.authorName}</span>
                  <span className="text-[#9CA3AF]">({c.authorEmail})</span>
                  {c.authorIsMuted && (
                    <span className="rounded-full bg-[#EF4444]/15 text-[#EF4444] px-2 py-0.5 text-[10px] font-bold">ĐANG BỊ CẤM BL</span>
                  )}
                  <span className="text-[#F5C542] font-semibold">• {c.filmTitle}</span>
                </div>
                <span className="text-[11px] text-[#9CA3AF]">{formatDateTime(c.createdAt)}</span>
              </div>

              <p className="text-sm text-[#D1D5DB] bg-[#191B24] rounded-xl p-3.5 border border-[#2E3346]/70">{c.content}</p>

              <div className="flex flex-wrap gap-2">
                {c.status === 'FLAGGED' && (
                  <button onClick={() => handleQuickAction(c.id, 'APPROVE')}
                    className="inline-flex items-center gap-1 rounded-lg bg-[#22C55E]/15 text-[#22C55E] px-3 py-1.5 text-xs font-bold cursor-pointer">
                    <Check className="w-3.5 h-3.5" /> Duyệt
                  </button>
                )}
                {!c.hasSpoiler && c.status !== 'DELETED' && (
                  <button onClick={() => handleQuickAction(c.id, 'MARK_SPOILER')}
                    className="inline-flex items-center gap-1 rounded-lg bg-[#F59E0B]/15 text-[#F59E0B] px-3 py-1.5 text-xs font-bold cursor-pointer">
                    <AlertTriangle className="w-3.5 h-3.5" /> Đánh dấu Spoiler
                  </button>
                )}
                {c.status !== 'HIDDEN' && c.status !== 'DELETED' && (
                  <button onClick={() => { setReasonModal({ item: c, action: 'HIDE' }); setReason(''); }}
                    className="inline-flex items-center gap-1 rounded-lg bg-[#EF4444]/15 text-[#EF4444] px-3 py-1.5 text-xs font-bold cursor-pointer">
                    <EyeOff className="w-3.5 h-3.5" /> Ẩn bình luận
                  </button>
                )}
                {c.status === 'HIDDEN' && (
                  <button onClick={() => { setReasonModal({ item: c, action: 'RESTORE' }); setReason(''); }}
                    className="inline-flex items-center gap-1 rounded-lg bg-[#38BDF8]/15 text-[#38BDF8] px-3 py-1.5 text-xs font-bold cursor-pointer">
                    <RotateCcw className="w-3.5 h-3.5" /> Khôi phục
                  </button>
                )}
                <button onClick={() => { setMuteTarget(c); setMuteReason(''); }}
                  className="inline-flex items-center gap-1 rounded-lg bg-[#272B3B] hover:text-[#EF4444] text-[#D1D5DB] px-3 py-1.5 text-xs font-semibold cursor-pointer">
                  <VolumeX className="w-3.5 h-3.5" /> {c.authorIsMuted ? 'Gỡ cấm bình luận' : 'Cấm bình luận'}
                </button>
              </div>
            </div>
          ))
        )}
      </div>

      <CursorPaginationBar
        pageNumber={pagination.pageNumber}
        hasPrevious={Boolean(data?.hasPrevious)}
        hasNext={Boolean(data?.hasNext)}
        isFetching={isFetching}
        itemCount={data?.items.length ?? 0}
        itemLabel="bình luận"
        onPrev={() => pagination.goPrev(data?.prevCursor ?? null)}
        onNext={() => pagination.goNext(data?.nextCursor ?? null)}
      />

      {/* Reason Modal */}
      {reasonModal && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/80 p-4">
          <form onSubmit={handleReasonSubmit} className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <h3 className="text-lg font-bold text-white">
              {reasonModal.action === 'HIDE' ? 'Ẩn bình luận vi phạm' : 'Khôi phục bình luận'}
            </h3>
            <textarea required minLength={5} maxLength={1000} rows={3} value={reason} onChange={(e) => setReason(e.target.value)}
              placeholder="Nhập lý do kiểm duyệt (5–1.000 ký tự, lưu vào Audit Log)..."
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] p-3 text-sm text-white outline-none" />
            {reasonModal.action === 'HIDE' && (
              <label className="flex items-center gap-2 text-xs text-[#D1D5DB] cursor-pointer">
                <input type="checkbox" checked={removeRating} onChange={(e) => setRemoveRating(e.target.checked)} className="accent-[#F5C542]" />
                Gỡ đánh giá sao của người dùng trên phim này & tính lại điểm trung bình
              </label>
            )}
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setReasonModal(null)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB]">Hủy</button>
              <button type="submit" className="rounded-xl bg-[#F5C542] text-[#191B24] font-bold px-5 py-2 text-xs cursor-pointer">Xác nhận</button>
            </div>
          </form>
        </div>
      )}

      {/* Mute Customer Modal */}
      {muteTarget && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/80 p-4">
          <form onSubmit={handleMuteSubmit} className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <h3 className="text-lg font-bold text-white">
              {muteTarget.authorIsMuted ? 'Gỡ hạn chế bình luận' : 'Tạm cấm bình luận khách hàng'}
            </h3>
            <p className="text-xs text-[#9CA3AF]">Tài khoản: <strong className="text-white">{muteTarget.authorEmail}</strong> (vẫn giữ quyền xem phim theo BR-CR-03).</p>
            {!muteTarget.authorIsMuted && (
              <div>
                <label className="block text-xs text-[#D1D5DB] mb-1">Thời hạn hạn chế</label>
                <select value={muteDays} onChange={(e) => setMuteDays(Number(e.target.value))}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white">
                  <option value={1}>24 giờ</option>
                  <option value={7}>7 ngày</option>
                  <option value={30}>30 ngày</option>
                </select>
              </div>
            )}
            <textarea required minLength={5} maxLength={1000} rows={3} value={muteReason} onChange={(e) => setMuteReason(e.target.value)}
              placeholder="Lý do kiểm duyệt (bắt buộc 5–1.000 ký tự)..."
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] p-3 text-sm text-white outline-none" />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setMuteTarget(null)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB]">Hủy</button>
              <button type="submit" className="rounded-xl bg-[#EF4444] text-white font-bold px-5 py-2 text-xs cursor-pointer">Xác nhận</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
