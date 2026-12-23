import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Search, Film, Users } from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { MovieCard } from '../../components/movie/MovieCard';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';

export const SearchPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const query = searchParams.get('q') || '';
  const [input, setInput] = useState(query);
  const [tab, setTab] = useState<'films' | 'people'>('films');
  const pagination = useCursorPagination(true);

  useEffect(() => {
    setInput(query);
    pagination.reset();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query]);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['search', query, pagination.cursor, pagination.direction],
    queryFn: () =>
      catalogService.searchFilms(query, {
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    enabled: query.trim().length > 0,
    placeholderData: keepPreviousData,
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!input.trim()) return;
    pagination.reset();
    setSearchParams({ q: input.trim() });
  };

  const filmItems = data?.films.items ?? [];

  return (
    <div className="mx-auto max-w-[1440px] px-4 lg:px-8 py-8 space-y-6">
      {/* Inline Search Bar */}
      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-4">
        <form onSubmit={handleSubmit} className="flex flex-col sm:flex-row gap-3">
          <div className="relative flex-1">
            <Search className="w-5 h-5 text-[#9CA3AF] absolute left-4 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              maxLength={100}
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Nhập tên phim tiếng Việt, tên gốc hoặc diễn viên (hỗ trợ tìm không dấu)..."
              className="w-full rounded-xl bg-[#272B3B] border border-[#2E3346] focus:border-[#F5C542] pl-12 pr-4 py-3 text-sm text-white placeholder-[#9CA3AF] outline-none"
            />
          </div>
          <button
            type="submit"
            className="rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-6 py-3 text-sm cursor-pointer"
          >
            Tìm kiếm
          </button>
        </form>

        {query && data && (
          <div className="flex flex-wrap items-center justify-between gap-4 pt-2 border-t border-[#2E3346]">
            <p className="text-sm text-[#9CA3AF]">
              Kết quả tìm kiếm cho <span className="font-bold text-white">&quot;{query}&quot;</span>:{' '}
              <span className="text-[#F5C542] font-semibold">
                {filmItems.length}{data.films.hasNext ? '+' : ''}
              </span>{' '}
              phim &amp;{' '}
              <span className="text-[#38BDF8] font-semibold">{data.people.length}</span> nghệ sĩ
            </p>
            <div className="flex gap-4">
              <button
                onClick={() => setTab('films')}
                className={`pb-2 text-sm font-semibold border-b-2 transition cursor-pointer flex items-center gap-1.5 ${
                  tab === 'films' ? 'border-[#F5C542] text-white' : 'border-transparent text-[#9CA3AF] hover:text-white'
                }`}
              >
                <Film className="w-4 h-4" /> Phim ({filmItems.length}{data.films.hasNext ? '+' : ''})
              </button>
              <button
                onClick={() => setTab('people')}
                className={`pb-2 text-sm font-semibold border-b-2 transition cursor-pointer flex items-center gap-1.5 ${
                  tab === 'people' ? 'border-[#F5C542] text-white' : 'border-transparent text-[#9CA3AF] hover:text-white'
                }`}
              >
                <Users className="w-4 h-4" /> Diễn viên / Đạo diễn ({data.people.length})
              </button>
            </div>
          </div>
        )}
      </div>

      {isLoading ? (
        <div className="py-16 text-center text-sm text-[#9CA3AF]">Đang tìm kiếm...</div>
      ) : !query ? (
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-16 text-center text-sm text-[#9CA3AF]">
          Nhập từ khóa vào ô tìm kiếm phía trên để khám phá kho phim Phim Bụi.
        </div>
      ) : tab === 'films' ? (
        filmItems.length ? (
          <div className="space-y-6">
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-4">
              {filmItems.map((film) => (
                <MovieCard key={film.id} film={film} />
              ))}
            </div>
            <CursorPaginationBar
              pageNumber={pagination.pageNumber}
              hasPrevious={Boolean(data?.films.hasPrevious)}
              hasNext={Boolean(data?.films.hasNext)}
              isFetching={isFetching}
              itemCount={filmItems.length}
              itemLabel="phim"
              onPrev={() => pagination.goPrev(data?.films.prevCursor ?? null)}
              onNext={() => pagination.goNext(data?.films.nextCursor ?? null)}
            />
          </div>
        ) : (
          <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-16 text-center space-y-2">
            <h3 className="text-lg font-bold text-white">Không tìm thấy kết quả phù hợp</h3>
            <p className="text-sm text-[#9CA3AF]">Hãy thử kiểm tra lại chính tả hoặc khám phá theo thể loại.</p>
          </div>
        )
      ) : data?.people.length ? (
        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-4">
          {data.people.map((p) => (
            <Link
              key={p.id}
              to={`/nghe-si/${p.id}`}
              className="rounded-2xl bg-[#202330] border border-[#2E3346] hover:border-[#F5C542] p-4 flex flex-col items-center text-center transition"
            >
              <img
                src={p.portraitUrl || '/seed-media/saigon-noir.jpg'}
                alt={p.fullName}
                className="w-24 h-24 rounded-full object-cover border-2 border-[#2E3346] mb-3"
              />
              <h3 className="text-sm font-bold text-white">{p.fullName}</h3>
              {p.originalName && <p className="text-xs text-[#9CA3AF] mt-0.5">{p.originalName}</p>}
              <span className="mt-2 rounded-full bg-[#38BDF8]/15 text-[#38BDF8] px-2.5 py-0.5 text-[10px] font-bold">
                {p.roleType === 'ACTOR' ? 'Diễn viên' : p.roleType === 'DIRECTOR' ? 'Đạo diễn' : 'Diễn viên & Đạo diễn'}
              </span>
            </Link>
          ))}
        </div>
      ) : (
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-16 text-center text-sm text-[#9CA3AF]">
          Không tìm thấy diễn viên hoặc đạo diễn nào khớp với &quot;{query}&quot;.
        </div>
      )}
    </div>
  );
};
