import React from 'react';
import { Link } from 'react-router-dom';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { History, Play, X } from 'lucide-react';
import { memberService } from '../../services/memberService';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';
import { formatDateTime, formatTimestamp, getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';

export const WatchHistoryPage: React.FC = () => {
  const pagination = useCursorPagination(true);

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['watch-history', pagination.cursor, pagination.direction],
    queryFn: () =>
      memberService.getWatchHistory({
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  });

  const handleRemove = async (filmId: string) => {
    try {
      await memberService.removeWatchHistory(filmId);
      toast.info('Đã xóa mục khỏi lịch sử xem tiếp');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const items = data?.items ?? [];

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <h1 className="text-2xl font-extrabold text-white">Danh sách xem tiếp</h1>
        <span className="rounded-full bg-[#F5C542]/15 text-[#F5C542] px-3 py-0.5 text-xs font-bold">
          {items.length}{data?.hasNext ? '+' : ''} phim
        </span>
      </div>

      {isLoading ? (
        <div className="text-sm text-[#9CA3AF] py-12 text-center">Đang tải lịch sử xem...</div>
      ) : items.length === 0 ? (
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-16 text-center space-y-3">
          <History className="w-12 h-12 text-[#9CA3AF] mx-auto" />
          <h3 className="text-lg font-bold text-white">Chưa có lịch sử xem</h3>
          <p className="text-sm text-[#9CA3AF]">Tiến độ phát phim của bạn sẽ tự động được đồng bộ tại đây.</p>
          <Link
            to="/phimhay"
            className="inline-block rounded-xl bg-[#F5C542] text-[#191B24] font-bold px-5 py-2.5 text-sm"
          >
            Xem phim ngay
          </Link>
        </div>
      ) : (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {items.map((item) => (
              <div
                key={item.id}
                className="group relative rounded-2xl bg-[#202330] border border-[#2E3346] hover:border-[#F5C542]/60 overflow-hidden transition"
              >
                <button
                  onClick={() => handleRemove(item.filmId)}
                  title="Xóa khỏi lịch sử"
                  className="absolute top-2.5 right-2.5 z-20 flex h-7 w-7 items-center justify-center rounded-full bg-[#191B24]/90 hover:bg-[#EF4444] text-white cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>

                <Link
                  to={
                    item.episodeId
                      ? `/xem-phim/${item.filmSlug}/${item.episodeId}?t=${item.lastTimestampSeconds}`
                      : `/xem-phim/${item.filmSlug}?t=${item.lastTimestampSeconds}`
                  }
                >
                  <div className="relative aspect-video bg-[#14161E]">
                    <img
                      src={item.backdropUrl || item.posterUrl || '/seed-media/saigon-noir.jpg'}
                      alt={item.filmViTitle}
                      className="h-full w-full object-cover group-hover:scale-105 transition duration-500"
                    />
                    <div className="absolute inset-0 bg-[#191B24]/50 opacity-0 group-hover:opacity-100 transition flex items-center justify-center">
                      <div className="flex h-12 w-12 items-center justify-center rounded-full bg-[#F5C542] text-[#191B24] shadow-xl">
                        <Play className="w-5 h-5 fill-[#191B24] ml-0.5" />
                      </div>
                    </div>
                    <div className="absolute bottom-0 left-0 right-0 h-1.5 bg-[#272B3B]">
                      <div
                        className="h-full bg-[#F5C542]"
                        style={{ width: `${Math.min(100, Number(item.progressPercent))}%` }}
                      />
                    </div>
                  </div>

                  <div className="p-4 space-y-1">
                    <h3 className="text-sm font-bold text-white group-hover:text-[#F5C542] truncate">
                      {item.filmViTitle}
                    </h3>
                    <p className="text-xs text-[#D1D5DB]">
                      {item.episodeNumber ? `Tập ${item.episodeNumber} • ` : ''}
                      Mốc {formatTimestamp(item.lastTimestampSeconds)} ({Math.round(Number(item.progressPercent))}%)
                    </p>
                    <p className="text-[11px] text-[#9CA3AF]">Xem lần cuối: {formatDateTime(item.lastWatchedAt)}</p>
                  </div>
                </Link>
              </div>
            ))}
          </div>

          <CursorPaginationBar
            pageNumber={pagination.pageNumber}
            hasPrevious={Boolean(data?.hasPrevious)}
            hasNext={Boolean(data?.hasNext)}
            isFetching={isFetching}
            itemCount={items.length}
            itemLabel="phim"
            onPrev={() => pagination.goPrev(data?.prevCursor ?? null)}
            onNext={() => pagination.goNext(data?.nextCursor ?? null)}
          />
        </div>
      )}
    </div>
  );
};
