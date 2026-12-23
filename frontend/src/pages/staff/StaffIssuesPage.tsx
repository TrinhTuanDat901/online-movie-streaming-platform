import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { AlertTriangle, CheckCircle2, PlayCircle, ExternalLink } from 'lucide-react';
import { staffService } from '../../services/staffService';
import { IssueReport } from '../../types';
import { formatDateTime, formatIssueCategory, formatIssueStatus, getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';

export const StaffIssuesPage: React.FC = () => {
  const [statusFilter, setStatusFilter] = useState<string>('OPEN');
  const [categoryFilter, setCategoryFilter] = useState<string>('');
  const pagination = useCursorPagination(true);
  const [resolveTarget, setResolveTarget] = useState<IssueReport | null>(null);
  const [resolveStatus, setResolveStatus] = useState<'RESOLVED' | 'REJECTED'>('RESOLVED');
  const [resolutionNote, setResolutionNote] = useState('');
  const [bulkSource, setBulkSource] = useState(false);

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['staff-issues', statusFilter, categoryFilter, pagination.cursor, pagination.direction],
    queryFn: () =>
      staffService.listIssues({
        status: statusFilter,
        category: categoryFilter,
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  });

  const handleTriage = async (id: string) => {
    try {
      await staffService.triageIssue(id);
      toast.info('Đã nhận xử lý phiếu báo lỗi (IN_PROGRESS)');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleResolveSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!resolveTarget) return;
    try {
      if (bulkSource && resolveTarget.streamingSourceId) {
        const count = await staffService.bulkResolveIssues(resolveTarget.streamingSourceId, resolveStatus, resolutionNote.trim());
        toast.success(`Đã xử lý hàng loạt ${count} phiếu báo lỗi cho cùng server!`);
      } else {
        await staffService.resolveIssue(resolveTarget.id, resolveStatus, resolutionNote.trim());
        toast.success('Đã cập nhật trạng thái phiếu báo lỗi và ghi Audit Log!');
      }
      setResolveTarget(null);
      setResolutionNote('');
      setBulkSource(false);
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-white">Hàng đợi Báo lỗi phát phim (Báo lỗi)</h1>
        <p className="text-xs text-[#9CA3AF] mt-1">Tiếp nhận sự cố từ Khách vãng lai & Thành viên, kiểm tra server nguồn phát và ghi chú xử lý bắt buộc (BR-OP-02).</p>
      </div>

      {/* Filter Bar */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap gap-2">
          {[
            { v: '', l: 'Tất cả' },
            { v: 'OPEN', l: 'Chờ xử lý (OPEN)' },
            { v: 'IN_PROGRESS', l: 'Đang xử lý' },
            { v: 'RESOLVED', l: 'Đã giải quyết' },
            { v: 'REJECTED', l: 'Từ chối' },
          ].map((pill) => (
            <button
              key={pill.v}
              onClick={() => { setStatusFilter(pill.v); pagination.reset(); }}
              className={`rounded-xl px-3.5 py-2 text-xs font-bold transition cursor-pointer ${
                statusFilter === pill.v
                  ? 'bg-[#F5C542] text-[#191B24]'
                  : 'bg-[#202330] border border-[#2E3346] text-[#D1D5DB]'
              }`}
            >
              {pill.l}
            </button>
          ))}
        </div>

        <select value={categoryFilter} onChange={(e) => { setCategoryFilter(e.target.value); pagination.reset(); }}
          className="rounded-xl bg-[#202330] border border-[#2E3346] px-3 py-2 text-xs text-white">
          <option value="">Tất cả loại lỗi</option>
          <option value="VIDEO_NOT_LOADING">Video không tải được</option>
          <option value="SUBTITLE_ISSUE">Lỗi phụ đề</option>
          <option value="WRONG_EPISODE">Sai tập phim</option>
          <option value="AUDIO_ISSUE">Lỗi âm thanh</option>
          <option value="OTHER">Khác</option>
        </select>
      </div>

      {/* Tickets List */}
      <div className="space-y-3">
        {isLoading ? (
          <div className="py-12 text-center text-sm text-[#9CA3AF]">Đang tải danh sách báo lỗi...</div>
        ) : !data?.items.length ? (
          <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-14 text-center text-sm text-[#9CA3AF]">
            Không có phiếu báo lỗi nào trong bộ lọc này.
          </div>
        ) : (
          data.items.map((item) => (
            <div key={item.id} className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
              <div className="space-y-1.5 min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                  <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                    item.status === 'OPEN' ? 'bg-[#EF4444]/15 text-[#EF4444]'
                      : item.status === 'IN_PROGRESS' ? 'bg-[#F59E0B]/15 text-[#F59E0B]'
                      : item.status === 'RESOLVED' ? 'bg-[#22C55E]/15 text-[#22C55E]'
                      : 'bg-[#9CA3AF]/15 text-[#9CA3AF]'
                  }`}>
                    {formatIssueStatus(item.status)}
                  </span>
                  <span className="rounded-md bg-[#272B3B] px-2 py-0.5 text-xs font-semibold text-[#F5C542] flex items-center gap-1">
                    <AlertTriangle className="w-3 h-3" /> {formatIssueCategory(item.issueCategory)}
                  </span>
                  <span className="text-xs text-[#9CA3AF]">{formatDateTime(item.createdAt)}</span>
                </div>

                <h3 className="text-base font-bold text-white">
                  {item.filmViTitle} {item.episodeNumber ? `— Tập ${item.episodeNumber}` : ''}
                </h3>
                <p className="text-xs text-[#D1D5DB]">
                  Người báo: <strong>{item.reporterEmail}</strong>
                  {item.serverLabel ? ` • Nguồn: ${item.serverLabel} (${item.audioVersion})` : ''}
                </p>
                {item.note && <p className="text-xs text-[#9CA3AF] bg-[#191B24] rounded-lg p-2.5 mt-1">{item.note}</p>}
                {item.resolutionNote && (
                  <p className="text-xs text-[#22C55E] mt-1">
                    Kết quả xử lý ({item.resolvedByStaffName}): {item.resolutionNote}
                  </p>
                )}
              </div>

              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <Link
                  to="/staff/films"
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[#38BDF8]/15 border border-[#38BDF8]/30 px-3 py-2 text-xs font-semibold text-[#38BDF8]"
                >
                  <ExternalLink className="w-3.5 h-3.5" /> Đi tới nguồn phát
                </Link>
                {item.status === 'OPEN' && (
                  <button
                    onClick={() => handleTriage(item.id)}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-[#272B3B] hover:bg-[#31364A] px-3.5 py-2 text-xs font-semibold text-white cursor-pointer"
                  >
                    <PlayCircle className="w-4 h-4 text-[#F59E0B]" /> Nhận xử lý
                  </button>
                )}
                {(item.status === 'OPEN' || item.status === 'IN_PROGRESS') && (
                  <button
                    onClick={() => { setResolveTarget(item); setResolveStatus('RESOLVED'); setResolutionNote(''); setBulkSource(false); }}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] px-4 py-2 text-xs font-bold text-[#191B24] cursor-pointer"
                  >
                    <CheckCircle2 className="w-4 h-4" /> Giải quyết
                  </button>
                )}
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
        itemLabel="phiếu"
        onPrev={() => pagination.goPrev(data?.prevCursor ?? null)}
        onNext={() => pagination.goNext(data?.nextCursor ?? null)}
      />

      {/* Resolution Modal */}
      {resolveTarget && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/80 p-4">
          <form onSubmit={handleResolveSubmit} className="w-full max-w-lg rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <h3 className="text-lg font-bold text-white">Xử lý báo lỗi — {resolveTarget.filmViTitle}</h3>
            <div className="flex gap-3">
              <button type="button" onClick={() => setResolveStatus('RESOLVED')}
                className={`flex-1 rounded-xl py-2.5 text-xs font-bold border cursor-pointer ${resolveStatus === 'RESOLVED' ? 'bg-[#22C55E]/15 border-[#22C55E] text-[#22C55E]' : 'bg-[#191B24] border-[#2E3346] text-[#9CA3AF]'}`}>
                Đã giải quyết (RESOLVED)
              </button>
              <button type="button" onClick={() => setResolveStatus('REJECTED')}
                className={`flex-1 rounded-xl py-2.5 text-xs font-bold border cursor-pointer ${resolveStatus === 'REJECTED' ? 'bg-[#EF4444]/15 border-[#EF4444] text-[#EF4444]' : 'bg-[#191B24] border-[#2E3346] text-[#9CA3AF]'}`}>
                Từ chối (REJECTED)
              </button>
            </div>

            <div>
              <label className="block text-xs text-[#D1D5DB] mb-1.5">Ghi chú xử lý (bắt buộc 5–1.000 ký tự) *</label>
              <textarea required minLength={5} maxLength={1000} rows={3} value={resolutionNote} onChange={(e) => setResolutionNote(e.target.value)}
                placeholder="Mô tả phương án đã thay thế link stream / sửa phụ đề..."
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] p-3 text-sm text-white outline-none" />
            </div>

            {resolveTarget.streamingSourceId && (
              <label className="flex items-center gap-2 text-xs text-[#F5C542] cursor-pointer">
                <input type="checkbox" checked={bulkSource} onChange={(e) => setBulkSource(e.target.checked)} className="accent-[#F5C542]" />
                Giải quyết hàng loạt tất cả phiếu đang mở của server "{resolveTarget.serverLabel}" (BR-OP-03)
              </label>
            )}

            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setResolveTarget(null)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB]">Hủy</button>
              <button type="submit" className={`rounded-xl font-bold px-5 py-2 text-xs cursor-pointer ${resolveStatus === 'RESOLVED' ? 'bg-[#22C55E] text-white' : 'bg-[#EF4444] text-white'}`}>
                Xác nhận
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
