import React, { useState, useEffect } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import {
  SlidersHorizontal,
  Film,
  LayoutGrid,
  TrendingUp,
  Tags,
  Globe,
} from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { MovieCard } from '../../components/movie/MovieCard';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';
import { AGE_RATING_OPTIONS } from '../../utils/format';

interface CatalogListPageProps {
  presetFormat?: 'MOVIE' | 'SERIES';
  mode?: 'format' | 'genre' | 'country' | 'topic' | 'all';
}

const YEARS = [2027, 2026, 2025, 2024, 2023, 2022, 2021, 2020];
const AUDIO_VERSIONS = [
  { value: 'VIETSUB', label: 'Vietsub' },
  { value: 'THUYET_MINH', label: 'Thuyết minh' },
  { value: 'LONG_TIENG', label: 'Lồng tiếng' },
];
const PAGE_SIZE = 20;

export const CatalogListPage: React.FC<CatalogListPageProps> = ({ presetFormat, mode = 'all' }) => {
  const { slug } = useParams();
  const [searchParams] = useSearchParams();
  const [drawerOpen, setDrawerOpen] = useState(false);

  const [format, setFormat] = useState<string>(presetFormat || searchParams.get('format') || '');
  const [genre, setGenre] = useState<string>(mode === 'genre' && slug ? slug : searchParams.get('genre') || '');
  const [country, setCountry] = useState<string>(mode === 'country' && slug ? slug : searchParams.get('country') || '');
  const [topic, setTopic] = useState<string>(mode === 'topic' && slug ? slug : searchParams.get('topic') || '');
  const [year, setYear] = useState<string>(searchParams.get('year') || '');
  const [audioVersion, setAudioVersion] = useState<string>(searchParams.get('audioVersion') || '');
  const [ageRating, setAgeRating] = useState<string>(searchParams.get('ageRating') || '');
  const [sort, setSort] = useState<string>(searchParams.get('sort') || 'updated');

  const pagination = useCursorPagination(true);

  useEffect(() => {
    setFormat(presetFormat || searchParams.get('format') || '');
    setGenre(mode === 'genre' && slug ? slug : searchParams.get('genre') || '');
    setCountry(mode === 'country' && slug ? slug : searchParams.get('country') || '');
    setTopic(mode === 'topic' && slug ? slug : searchParams.get('topic') || '');
    setYear(searchParams.get('year') || '');
    setAudioVersion(searchParams.get('audioVersion') || '');
    setAgeRating(searchParams.get('ageRating') || '');
    setSort(searchParams.get('sort') || 'updated');
    pagination.reset();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [presetFormat, mode, slug]);

  // Immediate auto-filter helpers (reset cursor to page 1 on every filter interaction)
  const updateFormat = (next: string) => {
    setFormat((prev) => (next && prev === next ? '' : next));
    pagination.reset();
  };
  const updateAudioVersion = (next: string) => {
    setAudioVersion((prev) => (next && prev === next ? '' : next));
    pagination.reset();
  };
  const updateCountry = (next: string) => {
    setCountry((prev) => (next && prev === next ? '' : next));
    pagination.reset();
  };
  const updateGenre = (next: string) => {
    setGenre((prev) => (next && prev === next ? '' : next));
    pagination.reset();
  };
  const updateTopic = (next: string) => {
    setTopic((prev) => (next && prev === next ? '' : next));
    pagination.reset();
  };
  const updateYear = (next: string) => {
    setYear(next);
    pagination.reset();
  };
  const updateAgeRating = (next: string) => {
    setAgeRating(next);
    pagination.reset();
  };
  const updateSort = (next: string) => {
    setSort(next);
    pagination.reset();
  };

  const applyQuickPreset = (preset: {
    format?: string;
    genre?: string;
    topic?: string;
    audioVersion?: string;
    sort?: string;
  }) => {
    setFormat(preset.format ?? '');
    setGenre(preset.genre ?? '');
    setTopic(preset.topic ?? '');
    setAudioVersion(preset.audioVersion ?? '');
    setCountry('');
    setYear('');
    setAgeRating('');
    setSort(preset.sort ?? 'updated');
    pagination.reset();
  };

  const { data: taxonomies } = useQuery({
    queryKey: ['taxonomies'],
    queryFn: () => catalogService.getTaxonomies(),
    staleTime: 300_000,
  });

  const { data: homepage } = useQuery({
    queryKey: ['homepage'],
    queryFn: () => catalogService.getHomepage(),
    staleTime: 300_000,
  });

  const activeFilters = { format, genre, country, topic, year, audioVersion, ageRating, sort };

  const { data: filmsPage, isLoading, isFetching } = useQuery({
    queryKey: ['films', activeFilters, pagination.cursor, pagination.direction],
    queryFn: () =>
      catalogService.listFilms({
        ...activeFilters,
        year: year ? Number(year) : undefined,
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: PAGE_SIZE,
      }),
    placeholderData: keepPreviousData,
  });

  const chipClass = (active: boolean) =>
    `rounded-lg px-3 py-1.5 text-xs font-medium border transition cursor-pointer ${
      active
        ? 'bg-[#F5C542]/15 border-[#F5C542] text-[#F5C542]'
        : 'bg-[#272B3B] border-[#2E3346] text-[#D1D5DB] hover:border-[#434A63] hover:text-white'
    }`;

  const items = filmsPage?.items ?? [];

  return (
    <div className="mx-auto max-w-[1440px] px-4 lg:px-8 py-8 space-y-6">
      {/* Compact Header: Home Link (left) + Filter Toggle (right) */}
      <div className="flex items-center justify-between gap-4">
        <Link
          to="/phimhay"
          className="text-sm font-medium text-[#9CA3AF] hover:text-[#F5C542] transition"
        >
          Trang chủ
        </Link>

        <button
          type="button"
          onClick={() => setDrawerOpen(!drawerOpen)}
          className="inline-flex items-center gap-2 rounded-xl bg-[#202330] hover:bg-[#272B3B] border border-[#2E3346] px-4 py-2.5 text-sm font-semibold text-white transition cursor-pointer"
        >
          <SlidersHorizontal className="w-4 h-4 text-[#F5C542]" />
          {drawerOpen ? 'Ẩn bộ lọc' : 'Bộ lọc'}
        </button>
      </div>

      {/* Auto-Filter Panel (filters immediately on every click/selection — no Reset/Apply buttons) */}
      {drawerOpen && (
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
            {/* Loại phim */}
            <div>
              <p className="text-xs font-semibold text-[#9CA3AF] uppercase mb-2">Loại phim</p>
              <div className="flex flex-wrap gap-1.5">
                {[
                  { v: '', l: 'Tất cả' },
                  { v: 'MOVIE', l: 'Phim lẻ' },
                  { v: 'SERIES', l: 'Phim bộ' },
                ].map((opt) => (
                  <button
                    key={opt.v}
                    type="button"
                    onClick={() => updateFormat(opt.v)}
                    className={chipClass(format === opt.v)}
                  >
                    {opt.l}
                  </button>
                ))}
              </div>
            </div>

            {/* Phiên bản âm thanh */}
            <div>
              <p className="text-xs font-semibold text-[#9CA3AF] uppercase mb-2">Phiên bản âm thanh</p>
              <div className="flex flex-wrap gap-1.5">
                <button
                  type="button"
                  onClick={() => updateAudioVersion('')}
                  className={chipClass(audioVersion === '')}
                >
                  Tất cả
                </button>
                {AUDIO_VERSIONS.map((opt) => (
                  <button
                    key={opt.value}
                    type="button"
                    onClick={() => updateAudioVersion(opt.value)}
                    className={chipClass(audioVersion === opt.value)}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>
            </div>

            {/* Năm phát hành & Phân loại tuổi */}
            <div className="grid grid-cols-2 gap-2.5">
              <div>
                <p className="text-xs font-semibold text-[#9CA3AF] uppercase mb-2">Năm sản xuất</p>
                <select
                  aria-label="Năm sản xuất"
                  value={year}
                  onChange={(e) => updateYear(e.target.value)}
                  className="w-full rounded-lg bg-[#272B3B] border border-[#2E3346] px-2.5 py-2 text-xs text-white outline-none focus:border-[#F5C542] cursor-pointer"
                >
                  <option value="">Tất cả năm</option>
                  {YEARS.map((y) => (
                    <option key={y} value={y}>{y}</option>
                  ))}
                </select>
              </div>
              <div>
                <p className="text-xs font-semibold text-[#9CA3AF] uppercase mb-2">Phân loại tuổi</p>
                <select
                  aria-label="Phân loại tuổi"
                  value={ageRating}
                  onChange={(e) => updateAgeRating(e.target.value)}
                  className="w-full rounded-lg bg-[#272B3B] border border-[#2E3346] px-2.5 py-2 text-xs text-white outline-none focus:border-[#F5C542] cursor-pointer"
                >
                  <option value="">Tất cả</option>
                  {AGE_RATING_OPTIONS.map((opt) => (
                    <option key={opt.value} value={opt.value}>{opt.label}</option>
                  ))}
                </select>
              </div>
            </div>

            {/* Sắp xếp */}
            <div>
              <p className="text-xs font-semibold text-[#9CA3AF] uppercase mb-2">Sắp xếp theo</p>
              <select
                aria-label="Sắp xếp theo"
                value={sort}
                onChange={(e) => updateSort(e.target.value)}
                className="w-full rounded-lg bg-[#272B3B] border border-[#2E3346] px-3 py-2 text-xs text-white outline-none focus:border-[#F5C542] cursor-pointer"
              >
                <option value="updated">Mới cập nhật</option>
                <option value="views">Lượt xem nhiều nhất</option>
                <option value="rating">Điểm đánh giá cao nhất</option>
                <option value="year">Năm phát hành mới nhất</option>
              </select>
            </div>
          </div>

          {/* Quốc gia & Thể loại Chips */}
          <div className="space-y-3 border-t border-[#2E3346] pt-4">
            <div>
              <p className="text-xs font-semibold text-[#9CA3AF] uppercase mb-2">Quốc gia</p>
              <div className="flex flex-wrap gap-1.5">
                <button type="button" onClick={() => updateCountry('')} className={chipClass(country === '')}>
                  Tất cả
                </button>
                {taxonomies?.countries.map((c) => (
                  <button
                    key={c.id}
                    type="button"
                    onClick={() => updateCountry(c.slug)}
                    className={chipClass(country === c.slug)}
                  >
                    {c.name}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <p className="text-xs font-semibold text-[#9CA3AF] uppercase mb-2">Thể loại</p>
              <div className="flex flex-wrap gap-1.5">
                <button type="button" onClick={() => updateGenre('')} className={chipClass(genre === '')}>
                  Tất cả
                </button>
                {taxonomies?.genres.map((g) => (
                  <button
                    key={g.id}
                    type="button"
                    onClick={() => updateGenre(g.slug)}
                    className={chipClass(genre === g.slug)}
                  >
                    {g.name}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Main Catalog Grid + Right Discovery Sidebar */}
      <div className="grid grid-cols-1 xl:grid-cols-[1fr_288px] gap-6 items-start">
        <div className="space-y-6 min-w-0">
          {isLoading ? (
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-4 animate-pulse">
              {Array.from({ length: 10 }).map((_, i) => (
                <div key={i} className="aspect-[2/3] rounded-xl bg-[#202330]" />
              ))}
            </div>
          ) : items.length === 0 ? (
            <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-16 px-4 text-center space-y-3">
              <Film className="w-12 h-12 text-[#9CA3AF] mx-auto" />
              <h3 className="text-lg font-bold text-white">Không tìm thấy phim phù hợp</h3>
              <p className="text-sm text-[#9CA3AF]">
                Hãy chọn lại mục &quot;Tất cả&quot; ở bộ lọc phía trên để xem toàn bộ danh mục phim.
              </p>
            </div>
          ) : (
            <div className={`space-y-6 transition-opacity duration-200 ${isFetching ? 'opacity-65' : 'opacity-100'}`}>
              <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-4">
                {items.map((film) => (
                  <MovieCard key={film.id} film={film} />
                ))}
              </div>

              <CursorPaginationBar
                pageNumber={pagination.pageNumber}
                hasPrevious={Boolean(filmsPage?.hasPrevious)}
                hasNext={Boolean(filmsPage?.hasNext)}
                isFetching={isFetching}
                itemCount={items.length}
                itemLabel="phim"
                onPrev={() => pagination.goPrev(filmsPage?.prevCursor ?? null)}
                onNext={() => pagination.goNext(filmsPage?.nextCursor ?? null)}
              />
            </div>
          )}
        </div>

        {/* Right Discovery Sidebar */}
        <aside className="hidden xl:block space-y-5">
          {/* Danh mục nổi bật */}
          <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 space-y-3">
            <h2 className="text-sm font-bold text-white flex items-center gap-2">
              <LayoutGrid className="w-4 h-4 text-[#F5C542]" /> Danh mục nổi bật
            </h2>
            <div className="grid grid-cols-2 gap-2">
              {[
                { label: 'Phim Mới', active: !format && !genre && !topic && !audioVersion && sort === 'updated', onClick: () => applyQuickPreset({ sort: 'updated' }) },
                { label: 'Phim Bộ', active: format === 'SERIES' && !genre && !topic, onClick: () => applyQuickPreset({ format: 'SERIES' }) },
                { label: 'Phim Lẻ', active: format === 'MOVIE' && !genre && !topic, onClick: () => applyQuickPreset({ format: 'MOVIE' }) },
                { label: 'Chiếu Rạp', active: topic === 'phim-chieu-rap', onClick: () => applyQuickPreset({ topic: 'phim-chieu-rap' }) },
                { label: 'Thuyết Minh', active: audioVersion === 'THUYET_MINH', onClick: () => applyQuickPreset({ audioVersion: 'THUYET_MINH' }) },
                { label: 'Lồng Tiếng', active: audioVersion === 'LONG_TIENG', onClick: () => applyQuickPreset({ audioVersion: 'LONG_TIENG' }) },
                { label: 'Hoạt Hình', active: genre === 'hoat-hinh', onClick: () => applyQuickPreset({ genre: 'hoat-hinh' }) },
                { label: 'Xem Nhiều', active: sort === 'views' && !format && !genre, onClick: () => applyQuickPreset({ sort: 'views' }) },
              ].map((btn) => (
                <button
                  key={btn.label}
                  type="button"
                  onClick={btn.onClick}
                  className={`rounded-xl px-3 py-2 text-xs font-bold border transition cursor-pointer ${
                    btn.active
                      ? 'bg-[#F5C542] border-[#F5C542] text-[#191B24]'
                      : 'bg-[#272B3B] border-[#2E3346] text-[#D1D5DB] hover:border-[#F5C542]/60 hover:text-white'
                  }`}
                >
                  {btn.label}
                </button>
              ))}
            </div>
          </div>

          {/* Top phim tuần này */}
          {homepage && homepage.topTrending.length > 0 && (
            <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 space-y-3">
              <h2 className="text-sm font-bold text-white flex items-center gap-2">
                <TrendingUp className="w-4 h-4 text-[#F5C542]" /> Top phim tuần này
              </h2>
              <div className="space-y-2.5">
                {homepage.topTrending.slice(0, 5).map((item) => (
                  <Link
                    key={item.id}
                    to={`/phim/${item.slug}`}
                    className="flex items-center gap-3 rounded-xl p-1.5 hover:bg-[#272B3B] transition group"
                  >
                    <span
                      className={`w-5 text-center text-sm font-extrabold shrink-0 ${
                        item.rank === 1
                          ? 'text-[#F5C542]'
                          : item.rank === 2
                            ? 'text-[#38BDF8]'
                            : item.rank === 3
                              ? 'text-[#F59E0B]'
                              : 'text-[#9CA3AF]'
                      }`}
                    >
                      {item.rank}
                    </span>
                    <img
                      src={item.posterUrl || '/seed-media/saigon-noir.jpg'}
                      alt={item.title}
                      className="w-10 h-14 rounded-lg object-cover shrink-0 bg-[#14161E]"
                    />
                    <div className="min-w-0 flex-1">
                      <p className="text-xs font-bold text-white group-hover:text-[#F5C542] truncate">
                        {item.title}
                      </p>
                      {item.subtitle && (
                        <p className="text-[11px] text-[#9CA3AF] truncate">{item.subtitle}</p>
                      )}
                      <p className="text-[10px] text-[#F5C542]/80 mt-0.5">{item.metricLabel}</p>
                    </div>
                  </Link>
                ))}
              </div>
            </div>
          )}

          {/* Thể loại phim */}
          {taxonomies && taxonomies.genres.length > 0 && (
            <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-bold text-white flex items-center gap-2">
                  <Tags className="w-4 h-4 text-[#F5C542]" /> Thể loại phim
                </h2>
                <button
                  type="button"
                  onClick={() => updateGenre('')}
                  className="text-[11px] text-[#9CA3AF] hover:text-[#F5C542] cursor-pointer"
                >
                  Tất cả
                </button>
              </div>
              <div className="flex flex-wrap gap-1.5">
                {taxonomies.genres.map((g) => (
                  <button
                    key={g.id}
                    type="button"
                    onClick={() => updateGenre(g.slug)}
                    className={chipClass(genre === g.slug)}
                  >
                    {g.name}
                  </button>
                ))}
              </div>
            </div>
          )}

          {/* Quốc gia */}
          {taxonomies && taxonomies.countries.length > 0 && (
            <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-bold text-white flex items-center gap-2">
                  <Globe className="w-4 h-4 text-[#F5C542]" /> Quốc gia
                </h2>
                <button
                  type="button"
                  onClick={() => updateCountry('')}
                  className="text-[11px] text-[#9CA3AF] hover:text-[#F5C542] cursor-pointer"
                >
                  Tất cả
                </button>
              </div>
              <div className="flex flex-wrap gap-1.5">
                {taxonomies.countries.map((c) => (
                  <button
                    key={c.id}
                    type="button"
                    onClick={() => updateCountry(c.slug)}
                    className={chipClass(country === c.slug)}
                  >
                    {c.name}
                  </button>
                ))}
              </div>
            </div>
          )}
        </aside>
      </div>
    </div>
  );
};
