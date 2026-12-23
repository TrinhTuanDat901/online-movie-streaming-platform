import React, { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Play,
  Heart,
  Info,
  ChevronRight,
  Flame,
  MessageSquare,
  TrendingUp,
  History,
  RefreshCw,
} from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { memberService } from '../../services/memberService';
import { useAuthStore } from '../../store/authStore';
import { MovieCard } from '../../components/movie/MovieCard';
import { formatAgeRating, formatAudioVersion, formatTimestamp, getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';

const TOPIC_GRADIENTS = [
  'from-amber-500/25 via-[#202330] to-[#202330] border-amber-500/30',
  'from-sky-500/25 via-[#202330] to-[#202330] border-sky-500/30',
  'from-rose-500/25 via-[#202330] to-[#202330] border-rose-500/30',
  'from-emerald-500/25 via-[#202330] to-[#202330] border-emerald-500/30',
  'from-purple-500/25 via-[#202330] to-[#202330] border-purple-500/30',
  'from-orange-500/25 via-[#202330] to-[#202330] border-orange-500/30',
];

export const HomePage: React.FC = () => {
  const { user, openMemberGate } = useAuthStore();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [bannerIndex, setBannerIndex] = useState(0);

  const { data: homepage, isLoading, isError, refetch } = useQuery({
    queryKey: ['homepage'],
    queryFn: () => catalogService.getHomepage(),
  });

  const { data: continueWatching } = useQuery({
    queryKey: ['watch-history', 'home'],
    queryFn: () => memberService.getWatchHistory({ size: 6 }),
    enabled: user?.role === 'CUSTOMER',
  });

  const banners = homepage?.heroBanners || [];
  useEffect(() => {
    if (banners.length <= 1) return;
    const timer = setInterval(() => {
      setBannerIndex((prev) => (prev + 1) % banners.length);
    }, 7500);
    return () => clearInterval(timer);
  }, [banners.length]);

  const activeBanner = banners[bannerIndex] || banners[0];

  const handleBannerFavorite = async (filmId: string) => {
    if (!user) {
      openMemberGate('lưu phim vào danh sách Yêu thích');
      return;
    }
    if (user.role !== 'CUSTOMER') {
      toast.info('Tính năng yêu thích dành cho tài khoản Thành viên');
      return;
    }
    try {
      await memberService.addFavorite(filmId);
      toast.success('Đã thêm phim vào danh sách Yêu thích!');
      queryClient.invalidateQueries({ queryKey: ['favorites'] });
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  if (isLoading) {
    return (
      <div className="mx-auto max-w-[1440px] px-4 lg:px-8 py-12 space-y-8 animate-pulse">
        <div className="h-[520px] rounded-3xl bg-[#202330]" />
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-6 gap-4">
          {Array.from({ length: 6 }).map((_, idx) => (
            <div key={idx} className="aspect-[2/3] rounded-xl bg-[#202330]" />
          ))}
        </div>
      </div>
    );
  }

  if (isError || !homepage) {
    return (
      <div className="mx-auto max-w-lg px-4 py-24 text-center space-y-4">
        <h2 className="text-xl font-bold text-white">Không thể tải dữ liệu trang chủ</h2>
        <p className="text-sm text-[#9CA3AF]">Hệ thống tạm thời gián đoạn kết nối. Vui lòng thử tải lại.</p>
        <button
          onClick={() => refetch()}
          className="inline-flex items-center gap-2 rounded-xl bg-[#F5C542] text-[#191B24] font-semibold px-5 py-2.5 cursor-pointer"
        >
          <RefreshCw className="w-4 h-4" /> Thử lại
        </button>
      </div>
    );
  }

  return (
    <div className="-mt-[68px]">
      {/* 1. Full-bleed Hero Banner Carousel */}
      {activeBanner && (
        <section className="relative min-h-[560px] lg:min-h-[650px] flex items-end overflow-hidden">
          <img
            src={activeBanner.bannerImageUrl}
            alt={activeBanner.filmViTitle}
            className="absolute inset-0 h-full w-full object-cover transition-all duration-700"
          />
          <div className="absolute inset-0 bg-gradient-to-r from-[#191B24] via-[#191B24]/75 to-transparent" />
          <div className="absolute inset-0 bg-gradient-to-t from-[#191B24] via-[#191B24]/30 to-transparent" />

          <div className="relative z-10 mx-auto max-w-[1440px] w-full px-4 lg:px-8 pt-32 pb-14 flex flex-col lg:flex-row lg:items-end justify-between gap-8">
            <div className="max-w-2xl space-y-4">
              <div>
                <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight text-white leading-tight drop-shadow">
                  {activeBanner.filmViTitle}
                </h1>
                {activeBanner.filmOriginalTitle && (
                  <p className="mt-1 text-base sm:text-lg font-medium text-[#F5C542]/90">
                    {activeBanner.filmOriginalTitle}
                  </p>
                )}
              </div>

              {/* Metadata Pills */}
              <div className="flex flex-wrap items-center gap-2 text-xs font-semibold">
                {activeBanner.qualityBadge && (
                  <span className="rounded-md bg-[#F5C542] text-[#191B24] px-2 py-1 font-extrabold">
                    {activeBanner.qualityBadge}
                  </span>
                )}
                {activeBanner.ageRating && (
                  <span className="rounded-md bg-[#272B3B]/90 border border-white/15 text-white px-2 py-1">
                    {formatAgeRating(activeBanner.ageRating)}
                  </span>
                )}
                {activeBanner.releaseYear && (
                  <span className="rounded-md bg-[#272B3B]/90 border border-white/15 text-[#D1D5DB] px-2 py-1">
                    {activeBanner.releaseYear}
                  </span>
                )}
                {activeBanner.averageRating ? (
                  <span className="rounded-md bg-[#272B3B]/90 border border-[#F5C542]/40 text-[#F5C542] px-2 py-1">
                    ★ {Number(activeBanner.averageRating).toFixed(1)}
                  </span>
                ) : null}
                {activeBanner.audioVersions?.map((v) => (
                  <span
                    key={v}
                    className="rounded-md bg-[#38BDF8]/15 border border-[#38BDF8]/35 text-[#38BDF8] px-2 py-1"
                  >
                    {formatAudioVersion(v)}
                  </span>
                ))}
              </div>

              {activeBanner.filmSynopsis && (
                <p className="text-sm sm:text-base text-[#D1D5DB] leading-relaxed line-clamp-3">
                  {activeBanner.filmSynopsis}
                </p>
              )}

              {/* Primary & Secondary CTAs */}
              <div className="flex flex-wrap items-center gap-3 pt-2">
                <button
                  onClick={() => navigate(`/xem-phim/${activeBanner.filmSlug}`)}
                  className="inline-flex items-center gap-2 rounded-full bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-7 py-3.5 text-sm shadow-xl shadow-[#F5C542]/20 transition cursor-pointer"
                >
                  <Play className="w-5 h-5 fill-[#191B24]" /> Xem ngay
                </button>
                <button
                  onClick={() => handleBannerFavorite(activeBanner.filmId)}
                  className="inline-flex items-center gap-2 rounded-full bg-[#272B3B]/90 hover:bg-[#32374B] border border-white/15 text-white font-semibold px-5 py-3.5 text-sm backdrop-blur transition cursor-pointer"
                >
                  <Heart className="w-4 h-4 text-[#F5C542]" /> Yêu thích
                </button>
                <Link
                  to={`/phim/${activeBanner.filmSlug}`}
                  className="inline-flex items-center gap-2 rounded-full bg-[#272B3B]/90 hover:bg-[#32374B] border border-white/15 text-white font-semibold px-5 py-3.5 text-sm backdrop-blur transition"
                >
                  <Info className="w-4 h-4" /> Chi tiết
                </Link>
              </div>
            </div>

            {/* Banner Thumbnail Selector */}
            {banners.length > 1 && (
              <div className="flex items-center gap-2.5 overflow-x-auto no-scrollbar pb-1">
                {banners.map((b, idx) => (
                  <button
                    key={b.id}
                    onClick={() => setBannerIndex(idx)}
                    className={`relative w-20 sm:w-24 aspect-video rounded-xl overflow-hidden border-2 transition shrink-0 cursor-pointer ${
                      idx === bannerIndex
                        ? 'border-[#F5C542] scale-105 shadow-lg shadow-[#F5C542]/25'
                        : 'border-white/20 opacity-65 hover:opacity-100'
                    }`}
                    title={b.filmViTitle}
                  >
                    <img src={b.bannerImageUrl} alt={b.filmViTitle} className="h-full w-full object-cover" />
                  </button>
                ))}
              </div>
            )}
          </div>
        </section>
      )}

      <div className="mx-auto max-w-[1440px] px-4 lg:px-8 space-y-12 mt-6">
        {/* 2. Continue Watching Row (Authenticated Customer Only - UC-CUS-01 A3) */}
        {user?.role === 'CUSTOMER' && continueWatching && continueWatching.items.length > 0 && (
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-xl font-bold text-white flex items-center gap-2">
                <History className="w-5 h-5 text-[#F5C542]" /> Xem tiếp của bạn
              </h2>
              <Link to="/tai-khoan/xem-tiep" className="text-xs font-semibold text-[#F5C542] hover:underline flex items-center gap-1">
                Quản lý lịch sử <ChevronRight className="w-4 h-4" />
              </Link>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
              {continueWatching.items.map((h) => (
                <Link
                  key={h.id}
                  to={
                    h.episodeId
                      ? `/xem-phim/${h.filmSlug}/${h.episodeId}?t=${h.lastTimestampSeconds}`
                      : `/xem-phim/${h.filmSlug}?t=${h.lastTimestampSeconds}`
                  }
                  className="group rounded-xl bg-[#202330] border border-[#2E3346] hover:border-[#F5C542]/60 overflow-hidden transition"
                >
                  <div className="relative aspect-video bg-[#14161E]">
                    <img
                      src={h.backdropUrl || h.posterUrl || '/seed-media/saigon-noir.jpg'}
                      alt={h.filmViTitle}
                      className="h-full w-full object-cover group-hover:scale-105 transition duration-500"
                    />
                    <div className="absolute inset-0 bg-[#191B24]/45 flex items-center justify-center opacity-0 group-hover:opacity-100 transition">
                      <div className="h-11 w-11 rounded-full bg-[#F5C542] text-[#191B24] flex items-center justify-center shadow-xl">
                        <Play className="w-5 h-5 fill-[#191B24] ml-0.5" />
                      </div>
                    </div>
                    <div className="absolute bottom-0 left-0 right-0 h-1.5 bg-[#272B3B]">
                      <div className="h-full bg-[#F5C542]" style={{ width: `${Math.min(100, Number(h.progressPercent))}%` }} />
                    </div>
                  </div>
                  <div className="p-3">
                    <p className="text-sm font-semibold text-white truncate group-hover:text-[#F5C542]">
                      {h.filmViTitle}
                    </p>
                    <p className="text-xs text-[#9CA3AF] mt-0.5">
                      {h.episodeNumber ? `Tập ${h.episodeNumber} • ` : ''}
                      Đã xem {formatTimestamp(h.lastTimestampSeconds)} ({Math.round(Number(h.progressPercent))}%)
                    </p>
                  </div>
                </Link>
              ))}
            </div>
          </section>
        )}

        {/* 3. Featured Topics (Chủ đề nổi bật) */}
        {homepage.featuredTopics.length > 0 && (
          <section className="space-y-4">
            <h2 className="text-xl font-bold text-white">Bạn đang quan tâm chủ đề gì?</h2>
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3.5">
              {homepage.featuredTopics.map((topic, i) => (
                <Link
                  key={topic.id}
                  to={`/chu-de/${topic.slug}`}
                  className={`group rounded-2xl border bg-gradient-to-br p-4 flex flex-col justify-between min-h-[112px] hover:-translate-y-1 transition ${
                    TOPIC_GRADIENTS[i % TOPIC_GRADIENTS.length]
                  }`}
                >
                  <h3 className="text-base font-bold text-white group-hover:text-[#F5C542] transition">
                    {topic.name}
                  </h3>
                  <span className="inline-flex items-center gap-1 text-xs font-medium text-[#D1D5DB] group-hover:text-[#F5C542]">
                    Xem chủ đề <ChevronRight className="w-3.5 h-3.5" />
                  </span>
                </Link>
              ))}
            </div>
          </section>
        )}

        {/* 4. Curated Movie & Regional Carousels */}
        {homepage.carousels.map((section) => (
          <section key={section.key} className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-xl font-bold text-white">{section.title}</h2>
              <Link
                to={section.linkUrl}
                className="inline-flex items-center gap-1 text-xs font-semibold text-[#F5C542] hover:underline"
              >
                Xem thêm <ChevronRight className="w-4 h-4" />
              </Link>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6 gap-4">
              {section.films.slice(0, 6).map((film) => (
                <MovieCard key={film.id} film={film} />
              ))}
            </div>
          </section>
        ))}

        {/* 5. Community Ranking Widgets (Sôi nổi nhất, Yêu thích nhất, Top bình luận, Thể loại Hot) */}
        <section className="space-y-4 pt-4">
          <h2 className="text-xl font-bold text-white">Bảng Xếp Hạng Cộng Đồng</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-5">
            {/* Sôi nổi nhất (Trending) */}
            <RankingCard
              title="Sôi nổi nhất"
              icon={<TrendingUp className="w-4 h-4 text-[#F5C542]" />}
              items={homepage.topTrending}
            />
            {/* Yêu thích nhất */}
            <RankingCard
              title="Yêu thích nhất"
              icon={<Heart className="w-4 h-4 text-[#EF4444]" />}
              items={homepage.topFavorited}
            />
            {/* Top bình luận */}
            <RankingCard
              title="Top bình luận"
              icon={<MessageSquare className="w-4 h-4 text-[#38BDF8]" />}
              items={homepage.topCommented}
            />
            {/* Thể loại Hot */}
            <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-4">
              <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
                <Flame className="w-4 h-4 text-[#F59E0B]" /> Thể loại Hot
              </h3>
              <div className="flex flex-wrap gap-2">
                {homepage.hotGenres.map((g, i) => (
                  <Link
                    key={g.id}
                    to={`/the-loai/${g.slug}`}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#272B3B] hover:bg-[#F5C542]/15 border border-[#2E3346] hover:border-[#F5C542] px-3 py-2 text-xs font-medium text-[#D1D5DB] hover:text-[#F5C542] transition"
                  >
                    <span className="font-extrabold text-[#F5C542]">#{i + 1}</span>
                    <span>{g.name}</span>
                  </Link>
                ))}
              </div>
            </div>
          </div>
        </section>
      </div>
    </div>
  );
};

const RankingCard: React.FC<{
  title: string;
  icon: React.ReactNode;
  items: { rank: number; id: string; slug: string; title: string; subtitle?: string; posterUrl?: string; metricLabel: string }[];
}> = ({ title, icon, items }) => (
  <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-3.5">
    <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
      {icon} {title}
    </h3>
    <div className="space-y-2.5">
      {items.map((item) => (
        <Link
          key={item.id}
          to={`/phim/${item.slug}`}
          className="flex items-center gap-3 rounded-xl p-1.5 hover:bg-[#272B3B] transition group"
        >
          <span
            className={`w-6 text-center text-sm font-extrabold shrink-0 ${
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
            className="w-10 h-13 rounded-lg object-cover shrink-0 bg-[#191B24]"
          />
          <div className="min-w-0 flex-1">
            <p className="text-sm font-semibold text-white group-hover:text-[#F5C542] truncate">{item.title}</p>
            <p className="text-[11px] text-[#9CA3AF] truncate">{item.metricLabel}</p>
          </div>
        </Link>
      ))}
    </div>
  </div>
);
