import React, { useState, useEffect } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Play,
  Heart,
  Plus,
  Share2,
  Star,
  Clock,
  Calendar,
  Eye,
  Check,
  Film as FilmIcon,
  X,
} from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { memberService } from '../../services/memberService';
import { useAuthStore } from '../../store/authStore';
import { MovieCard } from '../../components/movie/MovieCard';
import { CommentSection } from '../../components/movie/CommentSection';
import { formatAgeRating, formatAudioVersion, formatCompactViews, getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';

export const FilmDetailPage: React.FC = () => {
  const { slug } = useParams<{ slug: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { user, openMemberGate } = useAuthStore();

  const [selectedSeasonIdx, setSelectedSeasonIdx] = useState(0);
  const [watchlistModalOpen, setWatchlistModalOpen] = useState(false);
  const [trailerModalOpen, setTrailerModalOpen] = useState(false);
  const [newListName, setNewListName] = useState('');

  const { data: film, isLoading, isError, refetch } = useQuery({
    queryKey: ['film', slug],
    queryFn: () => catalogService.getFilmDetail(slug!),
    enabled: !!slug,
  });

  const { data: isFavorited = false, refetch: refetchFav } = useQuery({
    queryKey: ['favorite-check', film?.id],
    queryFn: () => memberService.checkFavorite(film!.id),
    enabled: !!film?.id && user?.role === 'CUSTOMER',
  });

  const { data: watchlists = [], refetch: refetchWatchlists } = useQuery({
    queryKey: ['watchlists'],
    queryFn: () => memberService.getWatchlists(),
    enabled: user?.role === 'CUSTOMER' && watchlistModalOpen,
  });

  useEffect(() => {
    setSelectedSeasonIdx(0);
  }, [slug]);

  if (isLoading) {
    return (
      <div className="mx-auto max-w-[1440px] px-4 lg:px-8 py-12 animate-pulse space-y-6">
        <div className="h-[440px] rounded-3xl bg-[#202330]" />
        <div className="h-40 rounded-2xl bg-[#202330]" />
      </div>
    );
  }

  if (isError || !film) {
    return (
      <div className="mx-auto max-w-lg px-4 py-24 text-center space-y-4">
        <h2 className="text-2xl font-bold text-white">404 — Không tìm thấy phim</h2>
        <p className="text-sm text-[#9CA3AF]">Bộ phim có thể đã bị ẩn hoặc đường dẫn không còn tồn tại.</p>
        <Link to="/phimhay" className="inline-block rounded-xl bg-[#F5C542] text-[#191B24] font-semibold px-6 py-2.5 text-sm">
          Quay về trang chủ /phimhay
        </Link>
      </div>
    );
  }

  const activeSeason = film.seasons[selectedSeasonIdx] || film.seasons[0];
  const firstEpisodeId = film.seasons[0]?.episodes[0]?.id;

  const handleWatchNow = () => {
    if (!film.hasActiveStream) return;
    if (film.format === 'SERIES' && firstEpisodeId) {
      navigate(`/xem-phim/${film.slug}/${firstEpisodeId}`);
    } else {
      navigate(`/xem-phim/${film.slug}`);
    }
  };

  const handleToggleFavorite = async () => {
    if (!user) return openMemberGate('lưu phim vào Yêu thích');
    if (user.role !== 'CUSTOMER') return toast.info('Chỉ tài khoản Thành viên mới sử dụng được Yêu thích');
    try {
      if (isFavorited) {
        await memberService.removeFavorite(film.id);
        toast.info('Đã bỏ lưu khỏi danh sách Yêu thích');
      } else {
        await memberService.addFavorite(film.id);
        toast.success('Đã thêm vào danh sách Yêu thích!');
      }
      refetchFav();
      queryClient.invalidateQueries({ queryKey: ['favorites'] });
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleOpenWatchlist = () => {
    if (!user) return openMemberGate('thêm phim vào Danh sách phát cá nhân');
    if (user.role !== 'CUSTOMER') return toast.info('Chỉ tài khoản Thành viên mới sử dụng được Danh sách phát');
    setWatchlistModalOpen(true);
  };

  const handleToggleWatchlistItem = async (watchlistId: string) => {
    try {
      const added = await memberService.toggleFilmInWatchlist(watchlistId, film.id);
      toast.success(added ? 'Đã thêm phim vào danh sách' : 'Đã gỡ phim khỏi danh sách');
      refetchWatchlists();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleQuickCreateWatchlist = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newListName.trim()) return;
    try {
      const created = await memberService.createWatchlist(newListName.trim());
      await memberService.toggleFilmInWatchlist(created.id, film.id);
      setNewListName('');
      toast.success(`Đã tạo danh sách "${created.name}" và thêm phim!`);
      refetchWatchlists();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleShare = () => {
    navigator.clipboard?.writeText(window.location.href);
    toast.success('Đã sao chép đường dẫn bộ phim!');
  };

  return (
    <div className="-mt-[68px]">
      {/* Hero Backdrop Banner */}
      <section className="relative min-h-[520px] flex items-end overflow-hidden">
        <img
          src={film.backdropUrl || film.posterUrl || '/seed-media/saigon-noir.jpg'}
          alt={film.viTitle}
          className="absolute inset-0 h-full w-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-r from-[#191B24] via-[#191B24]/85 to-[#191B24]/30" />
        <div className="absolute inset-0 bg-gradient-to-t from-[#191B24] via-[#191B24]/50 to-transparent" />

        <div className="relative z-10 mx-auto max-w-[1440px] w-full px-4 lg:px-8 pt-28 pb-10">
          <div className="flex flex-col md:flex-row gap-8 items-start">
            {/* Poster */}
            <div className="w-44 sm:w-56 shrink-0 rounded-2xl overflow-hidden border-2 border-[#2E3346] shadow-2xl bg-[#202330]">
              <img
                src={film.posterUrl || '/seed-media/saigon-noir.jpg'}
                alt={film.viTitle}
                className="w-full aspect-[2/3] object-cover"
              />
            </div>

            {/* Metadata & Primary Actions */}
            <div className="flex-1 space-y-4">
              <div>
                <h1 className="text-3xl sm:text-4xl font-extrabold text-white leading-tight">{film.viTitle}</h1>
                {film.originalTitle && (
                  <p className="text-base sm:text-lg text-[#F5C542] font-medium mt-1">{film.originalTitle}</p>
                )}
              </div>

              <div className="flex flex-wrap items-center gap-2 text-xs font-semibold">
                {film.qualityBadge && (
                  <span className="rounded-md bg-[#F5C542] text-[#191B24] px-2.5 py-1 font-extrabold">
                    {film.qualityBadge}
                  </span>
                )}
                {film.episodeProgressBadge && (
                  <span className="rounded-md bg-[#22C55E]/15 border border-[#22C55E]/40 text-[#22C55E] px-2.5 py-1">
                    {film.episodeProgressBadge}
                  </span>
                )}
                {film.ageRating && (
                  <span className="rounded-md bg-[#272B3B] border border-[#2E3346] text-white px-2.5 py-1">
                    {formatAgeRating(film.ageRating)}
                  </span>
                )}
                {film.releaseYear && (
                  <span className="inline-flex items-center gap-1 rounded-md bg-[#272B3B] px-2.5 py-1 text-[#D1D5DB]">
                    <Calendar className="w-3.5 h-3.5 text-[#F5C542]" /> {film.releaseYear}
                  </span>
                )}
                {film.durationMinutes && (
                  <span className="inline-flex items-center gap-1 rounded-md bg-[#272B3B] px-2.5 py-1 text-[#D1D5DB]">
                    <Clock className="w-3.5 h-3.5 text-[#F5C542]" /> {film.durationMinutes} phút
                  </span>
                )}
                <span className="inline-flex items-center gap-1 rounded-md bg-[#272B3B] px-2.5 py-1 text-[#F5C542]">
                  <Star className="w-3.5 h-3.5 fill-[#F5C542]" /> {Number(film.averageRating || 0).toFixed(1)}/10
                </span>
                <span className="inline-flex items-center gap-1 rounded-md bg-[#272B3B] px-2.5 py-1 text-[#9CA3AF]">
                  <Eye className="w-3.5 h-3.5" /> {formatCompactViews(film.viewCount)} lượt xem
                </span>
              </div>

              {film.audioVersions && film.audioVersions.length > 0 && (
                <div className="flex flex-wrap gap-1.5">
                  {film.audioVersions.map((v) => (
                    <span
                      key={v}
                      className="rounded-full bg-[#38BDF8]/15 border border-[#38BDF8]/30 px-3 py-0.5 text-xs font-medium text-[#38BDF8]"
                    >
                      {formatAudioVersion(v)}
                    </span>
                  ))}
                </div>
              )}

              {/* Action Buttons */}
              <div className="flex flex-wrap items-center gap-3 pt-2">
                {film.hasActiveStream ? (
                  <button
                    onClick={handleWatchNow}
                    className="inline-flex items-center gap-2 rounded-full bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-7 py-3 text-sm shadow-xl shadow-[#F5C542]/20 transition cursor-pointer"
                  >
                    <Play className="w-5 h-5 fill-[#191B24]" /> Xem ngay
                  </button>
                ) : (
                  <button
                    disabled
                    className="inline-flex items-center gap-2 rounded-full bg-[#272B3B] border border-[#2E3346] text-[#9CA3AF] font-semibold px-6 py-3 text-sm cursor-not-allowed"
                  >
                    Sắp chiếu / Chưa có nguồn phát
                  </button>
                )}

                {film.trailerUrl && (
                  <button
                    onClick={() => setTrailerModalOpen(true)}
                    className="inline-flex items-center gap-2 rounded-full bg-[#272B3B] hover:bg-[#32374B] border border-[#2E3346] text-white font-semibold px-5 py-3 text-sm transition cursor-pointer"
                  >
                    <FilmIcon className="w-4 h-4 text-[#F5C542]" /> Xem Trailer
                  </button>
                )}

                <button
                  onClick={handleToggleFavorite}
                  className={`inline-flex items-center gap-2 rounded-full border px-5 py-3 text-sm font-semibold transition cursor-pointer ${
                    isFavorited
                      ? 'bg-[#EF4444]/15 border-[#EF4444] text-[#EF4444]'
                      : 'bg-[#272B3B] hover:bg-[#32374B] border-[#2E3346] text-white'
                  }`}
                >
                  <Heart className={`w-4 h-4 ${isFavorited ? 'fill-[#EF4444]' : ''}`} />
                  {isFavorited ? 'Đã yêu thích' : 'Yêu thích'}
                </button>

                <button
                  onClick={handleOpenWatchlist}
                  className="inline-flex items-center gap-2 rounded-full bg-[#272B3B] hover:bg-[#32374B] border border-[#2E3346] text-white font-semibold px-5 py-3 text-sm transition cursor-pointer"
                >
                  <Plus className="w-4 h-4 text-[#F5C542]" /> Thêm vào danh sách
                </button>

                <button
                  onClick={handleShare}
                  className="inline-flex items-center gap-2 rounded-full bg-[#272B3B] hover:bg-[#32374B] border border-[#2E3346] text-[#D1D5DB] px-4 py-3 text-sm transition cursor-pointer"
                >
                  <Share2 className="w-4 h-4" /> Chia sẻ
                </button>
              </div>

              {/* Synopsis & Taxonomy Links */}
              <div className="pt-2 space-y-3 max-w-3xl">
                {film.synopsis && (
                  <p className="text-sm sm:text-base text-[#D1D5DB] leading-relaxed">{film.synopsis}</p>
                )}
                <div className="flex flex-wrap gap-x-6 gap-y-2 text-xs text-[#9CA3AF]">
                  {film.genres.length > 0 && (
                    <div>
                      <span className="font-semibold text-white">Thể loại: </span>
                      {film.genres.map((g, i) => (
                        <React.Fragment key={g.id}>
                          <Link to={`/the-loai/${g.slug}`} className="hover:text-[#F5C542]">
                            {g.name}
                          </Link>
                          {i < film.genres.length - 1 ? ', ' : ''}
                        </React.Fragment>
                      ))}
                    </div>
                  )}
                  {film.countries.length > 0 && (
                    <div>
                      <span className="font-semibold text-white">Quốc gia: </span>
                      {film.countries.map((c, i) => (
                        <React.Fragment key={c.id}>
                          <Link to={`/quoc-gia/${c.slug}`} className="hover:text-[#F5C542]">
                            {c.name}
                          </Link>
                          {i < film.countries.length - 1 ? ', ' : ''}
                        </React.Fragment>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-[1440px] px-4 lg:px-8 py-8 space-y-10">
        {/* Seasons & Episodes Grid (for TV Series) */}
        {film.format === 'SERIES' && film.seasons.length > 0 && (
          <section className="rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h2 className="text-lg font-bold text-white">Danh sách tập phim</h2>
              <div className="flex flex-wrap gap-2">
                {film.seasons.map((s, idx) => (
                  <button
                    key={s.id}
                    onClick={() => setSelectedSeasonIdx(idx)}
                    className={`rounded-xl px-4 py-2 text-xs font-bold transition cursor-pointer ${
                      idx === selectedSeasonIdx
                        ? 'bg-[#F5C542] text-[#191B24]'
                        : 'bg-[#272B3B] text-[#D1D5DB] hover:bg-[#31364A]'
                    }`}
                  >
                    Mùa {s.seasonNumber} {s.title ? `— ${s.title}` : ''} ({s.episodes.length} tập)
                  </button>
                ))}
              </div>
            </div>

            {activeSeason && activeSeason.episodes.length > 0 ? (
              <div className="grid grid-cols-2 sm:grid-cols-4 md:grid-cols-6 lg:grid-cols-8 gap-2.5">
                {activeSeason.episodes.map((ep) => (
                  <Link
                    key={ep.id}
                    to={`/xem-phim/${film.slug}/${ep.id}`}
                    className="group rounded-xl bg-[#272B3B] hover:bg-[#F5C542] border border-[#2E3346] hover:border-[#F5C542] px-3 py-2.5 text-center transition"
                  >
                    <p className="text-sm font-bold text-white group-hover:text-[#191B24]">
                      Tập {ep.episodeNumber}
                    </p>
                    <p className="text-[11px] text-[#9CA3AF] group-hover:text-[#191B24]/80 truncate mt-0.5">
                      {ep.title}
                    </p>
                  </Link>
                ))}
              </div>
            ) : (
              <p className="text-sm text-[#9CA3AF]">Các tập phim đang được cập nhật...</p>
            )}
          </section>
        )}

        {/* Cast & Directors */}
        {film.credits.length > 0 && (
          <section className="space-y-4">
            <h2 className="text-lg font-bold text-white">Diễn viên & Đạo diễn</h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4">
              {film.credits.map((c) => (
                <Link
                  key={`${c.personId}-${c.role}`}
                  to={`/nghe-si/${c.personId}`}
                  className="rounded-xl bg-[#202330] border border-[#2E3346] hover:border-[#F5C542] p-3.5 flex items-center gap-3.5 transition"
                >
                  <img
                    src={c.portraitUrl || '/seed-media/saigon-noir.jpg'}
                    alt={c.fullName}
                    className="w-12 h-12 rounded-full object-cover border border-[#2E3346] shrink-0"
                  />
                  <div className="min-w-0">
                    <p className="text-sm font-bold text-white truncate">{c.fullName}</p>
                    <p className="text-xs text-[#9CA3AF] truncate">
                      {c.role === 'DIRECTOR' ? 'Đạo diễn' : c.characterName || 'Diễn viên'}
                    </p>
                  </div>
                </Link>
              ))}
            </div>
          </section>
        )}

        {/* Comments & Ratings */}
        <CommentSection
          filmId={film.id}
          averageRating={film.averageRating}
          ratingCount={film.ratingCount}
          onRatingUpdated={() => refetch()}
        />

        {/* Recommended Films */}
        {film.recommendedFilms.length > 0 && (
          <section className="space-y-4 pt-4">
            <h2 className="text-xl font-bold text-white">Phim đề xuất dành cho bạn</h2>
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-6 gap-4">
              {film.recommendedFilms.map((rec) => (
                <MovieCard key={rec.id} film={rec} />
              ))}
            </div>
          </section>
        )}
      </div>

      {/* Add to Watchlist Modal */}
      {watchlistModalOpen && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/75 backdrop-blur-sm p-4">
          <div className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4 shadow-2xl">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-white">Lưu vào Danh sách phát</h3>
              <button onClick={() => setWatchlistModalOpen(false)} className="text-[#9CA3AF] hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="space-y-2 max-h-60 overflow-y-auto">
              {watchlists.length === 0 ? (
                <p className="text-xs text-[#9CA3AF] text-center py-4">Bạn chưa có danh sách phát nào. Hãy tạo mới bên dưới.</p>
              ) : (
                watchlists.map((wl) => {
                  const contains = wl.films.some((f) => f.id === film.id);
                  return (
                    <button
                      key={wl.id}
                      onClick={() => handleToggleWatchlistItem(wl.id)}
                      className={`w-full flex items-center justify-between rounded-xl border px-4 py-3 text-sm transition cursor-pointer ${
                        contains
                          ? 'bg-[#F5C542]/14 border-[#F5C542] text-white font-semibold'
                          : 'bg-[#191B24] border-[#2E3346] text-[#D1D5DB] hover:border-[#434A63]'
                      }`}
                    >
                      <span>{wl.name} ({wl.filmCount})</span>
                      {contains && <Check className="w-4 h-4 text-[#F5C542]" />}
                    </button>
                  );
                })
              )}
            </div>

            <form onSubmit={handleQuickCreateWatchlist} className="flex gap-2 pt-2 border-t border-[#2E3346]">
              <input
                type="text"
                maxLength={60}
                value={newListName}
                onChange={(e) => setNewListName(e.target.value)}
                placeholder="Tên danh sách mới..."
                className="flex-1 rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3 py-2 text-sm text-white outline-none"
              />
              <button
                type="submit"
                className="rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-4 py-2 text-xs cursor-pointer"
              >
                Tạo & Lưu
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Trailer Modal */}
      {trailerModalOpen && film.trailerUrl && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/85 p-4">
          <div className="w-full max-w-4xl rounded-2xl bg-[#202330] border border-[#2E3346] overflow-hidden shadow-2xl">
            <div className="flex items-center justify-between px-5 py-3 border-b border-[#2E3346]">
              <h3 className="text-sm font-bold text-white">Trailer chính thức — {film.viTitle}</h3>
              <button onClick={() => setTrailerModalOpen(false)} className="text-[#9CA3AF] hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>
            <video src={film.trailerUrl} controls autoPlay className="w-full aspect-video bg-black" />
          </div>
        </div>
      )}
    </div>
  );
};
