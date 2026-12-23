import React from 'react';
import { Link } from 'react-router-dom';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Heart, X } from 'lucide-react';
import { memberService } from '../../services/memberService';
import { MovieCard } from '../../components/movie/MovieCard';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const FavoritesPage: React.FC = () => {
  const pagination = useCursorPagination(true);

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['favorites', pagination.cursor, pagination.direction],
    queryFn: () =>
      memberService.getFavorites({
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  });

  const handleRemove = async (filmId: string) => {
    try {
      await memberService.removeFavorite(filmId);
      toast.info('Đã bỏ lưu khỏi danh sách Yêu thích');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const items = data?.items ?? [];

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <h1 className="text-2xl font-extrabold text-white">Phim yêu thích</h1>
        <span className="rounded-full bg-[#F5C542]/15 text-[#F5C542] px-3 py-0.5 text-xs font-bold">
          {items.length}{data?.hasNext ? '+' : ''} phim
        </span>
      </div>

      {isLoading ? (
        <div className="text-sm text-[#9CA3AF] py-12 text-center">Đang tải danh sách yêu thích...</div>
      ) : items.length === 0 ? (
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-16 px-4 text-center space-y-3">
          <Heart className="w-12 h-12 text-[#9CA3AF] mx-auto" />
          <h3 className="text-lg font-bold text-white">Chưa có phim yêu thích nào</h3>
          <p className="text-sm text-[#9CA3AF]">Nhấn biểu tượng trái tim trên bất kỳ bộ phim nào để lưu vào đây.</p>
          <Link
            to="/phimhay"
            className="inline-block rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-5 py-2.5 text-sm"
          >
            Khám phá Phim Hay
          </Link>
        </div>
      ) : (
        <div className="space-y-6">
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-4">
            {items.map((film) => (
              <div key={film.id} className="flex flex-col gap-2">
                <MovieCard film={film} />
                <button
                  onClick={() => handleRemove(film.id)}
                  className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#202330] hover:bg-[#EF4444]/15 border border-[#2E3346] hover:border-[#EF4444]/50 py-1.5 text-xs font-medium text-[#9CA3AF] hover:text-[#EF4444] transition cursor-pointer"
                >
                  <X className="w-3.5 h-3.5" /> Bỏ yêu thích
                </button>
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
