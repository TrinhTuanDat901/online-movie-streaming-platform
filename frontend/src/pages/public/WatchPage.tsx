import React, { useState, useEffect, useMemo } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  AlertTriangle,
  ArrowLeft,
  Heart,
  Server,
  Volume2,
  SkipForward,
  CheckCircle2,
} from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { memberService } from '../../services/memberService';
import { useAuthStore } from '../../store/authStore';
import { VideoPlayer } from '../../components/player/VideoPlayer';
import { ReportIssueModal } from '../../components/player/ReportIssueModal';
import { CommentSection } from '../../components/movie/CommentSection';
import { formatAudioVersion, getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';

export const WatchPage: React.FC = () => {
  const { slug, episodeId: routeEpisodeId } = useParams<{ slug: string; episodeId?: string }>();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { user, openMemberGate } = useAuthStore();

  const initialT = Number(searchParams.get('t') || 0);

  const [selectedAudio, setSelectedAudio] = useState<string>('');
  const [selectedSourceId, setSelectedSourceId] = useState<string>('');
  const [theaterMode, setTheaterMode] = useState(false);
  const [autoNext, setAutoNext] = useState(true);
  const [reportOpen, setReportOpen] = useState(false);

  const { data: film, isLoading: filmLoading, refetch: refetchFilm } = useQuery({
    queryKey: ['film', slug],
    queryFn: () => catalogService.getFilmDetail(slug!),
    enabled: !!slug,
  });

  // Resolve active episode for SERIES
  const allEpisodes = useMemo(() => {
    if (!film) return [];
    return film.seasons.flatMap((s) =>
      s.episodes.map((ep) => ({ ...ep, seasonNumber: s.seasonNumber, seasonTitle: s.title }))
    );
  }, [film]);

  const activeEpisode = useMemo(() => {
    if (!film || film.format !== 'SERIES') return undefined;
    if (routeEpisodeId) {
      return allEpisodes.find((e) => e.id === routeEpisodeId) || allEpisodes[0];
    }
    return allEpisodes[0];
  }, [film, routeEpisodeId, allEpisodes]);

  const activeEpisodeIdx = activeEpisode ? allEpisodes.findIndex((e) => e.id === activeEpisode.id) : -1;
  const nextEpisode = activeEpisodeIdx >= 0 && activeEpisodeIdx + 1 < allEpisodes.length
    ? allEpisodes[activeEpisodeIdx + 1]
    : undefined;

  const { data: playback, isLoading: streamLoading } = useQuery({
    queryKey: ['playback', film?.id, activeEpisode?.id],
    queryFn: () => catalogService.getPlayback(film!.id, activeEpisode?.id),
    enabled: !!film?.id && (film.format === 'MOVIE' || !!activeEpisode?.id),
  });

  // Initialize default audio version & priority server
  useEffect(() => {
    if (!playback || playback.sources.length === 0) return;
    const versions = Object.keys(playback.sourcesByAudioVersion);
    if (versions.length > 0) {
      const nextAudio = versions.includes(selectedAudio) ? selectedAudio : versions[0];
      setSelectedAudio(nextAudio);
      const list = playback.sourcesByAudioVersion[nextAudio] || [];
      setSelectedSourceId(list[0]?.id || playback.sources[0].id);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [playback]);

  const audioVersions = playback ? Object.keys(playback.sourcesByAudioVersion) : [];
  const serversForAudio = (playback && selectedAudio ? playback.sourcesByAudioVersion[selectedAudio] : []) || [];
  const activeSource = serversForAudio.find((s) => s.id === selectedSourceId) || serversForAudio[0];

  const handleAudioSwitch = (audio: string) => {
    setSelectedAudio(audio);
    const list = playback?.sourcesByAudioVersion[audio] || [];
    if (list[0]) setSelectedSourceId(list[0].id);
  };

  const handleProgressSync = (currentSeconds: number, durationSeconds: number) => {
    if (!film || durationSeconds <= 0) return;
    const pct = Math.min(100, Number(((currentSeconds / durationSeconds) * 100).toFixed(2)));
    if (user?.role === 'CUSTOMER') {
      memberService
        .upsertWatchProgress({
          filmId: film.id,
          episodeId: activeEpisode?.id,
          lastTimestampSeconds: currentSeconds,
          progressPercent: pct,
        })
        .catch(() => {});
    } else {
      // Optional browser-local storage for Guest (BR-CE-05)
      try {
        localStorage.setItem(
          `phimbui_guest_progress_${film.id}`,
          JSON.stringify({ episodeId: activeEpisode?.id, seconds: currentSeconds, pct })
        );
      } catch {
        // ignore storage quota errors
      }
    }
  };

  const handleQuickFavorite = async () => {
    if (!user) return openMemberGate('lưu phim vào Yêu thích');
    if (user.role !== 'CUSTOMER' || !film) return;
    try {
      await memberService.addFavorite(film.id);
      toast.success('Đã thêm phim vào danh sách Yêu thích!');
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  if (filmLoading) {
    return <div className="py-24 text-center text-sm text-[#9CA3AF]">Đang tải trình phát phim...</div>;
  }

  if (!film) {
    return (
      <div className="py-24 text-center space-y-3">
        <h2 className="text-xl font-bold text-white">Không tìm thấy bộ phim</h2>
        <Link to="/phimhay" className="text-sm text-[#F5C542] hover:underline">Quay lại trang chủ</Link>
      </div>
    );
  }

  return (
    <div className={`min-h-screen transition-colors duration-300 ${theaterMode ? 'bg-[#0F1117]' : 'bg-[#191B24]'}`}>
      <div className={`mx-auto px-4 lg:px-8 py-6 space-y-6 ${theaterMode ? 'max-w-[1600px]' : 'max-w-[1360px]'}`}>
        {/* Top Breadcrumb Bar */}
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <Link
              to={`/phim/${film.slug}`}
              className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#202330] border border-[#2E3346] text-[#D1D5DB] hover:border-[#F5C542] hover:text-[#F5C542] transition shrink-0"
            >
              <ArrowLeft className="w-4 h-4" />
            </Link>
            <div className="min-w-0">
              <h1 className="text-lg sm:text-xl font-bold text-white truncate">
                {film.viTitle}
                {activeEpisode ? ` — Tập ${activeEpisode.episodeNumber}` : ''}
              </h1>
              <p className="text-xs text-[#9CA3AF] truncate">
                {activeEpisode ? activeEpisode.title : film.originalTitle}
                {user?.role === 'CUSTOMER' && (
                  <span className="ml-2 inline-flex items-center gap-1 text-[#22C55E]">
                    <CheckCircle2 className="w-3 h-3" /> Tự động đồng bộ tiến độ xem
                  </span>
                )}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            {nextEpisode && (
              <button
                onClick={() => navigate(`/xem-phim/${film.slug}/${nextEpisode.id}`)}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#272B3B] hover:bg-[#31364A] border border-[#2E3346] px-3.5 py-2 text-xs font-semibold text-white transition cursor-pointer"
              >
                <SkipForward className="w-4 h-4 text-[#F5C542]" /> Tập tiếp theo
              </button>
            )}
            <button
              onClick={handleQuickFavorite}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#272B3B] hover:bg-[#31364A] border border-[#2E3346] px-3.5 py-2 text-xs font-semibold text-white transition cursor-pointer"
            >
              <Heart className="w-4 h-4 text-[#F5C542]" /> Yêu thích
            </button>
            <button
              onClick={() => setReportOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#272B3B] hover:bg-[#EF4444]/15 border border-[#EF4444]/40 px-3.5 py-2 text-xs font-semibold text-[#EF4444] transition cursor-pointer"
            >
              <AlertTriangle className="w-4 h-4" /> Báo lỗi
            </button>
          </div>
        </div>

        {/* Integrated Video Player */}
        {streamLoading ? (
          <div className="aspect-video rounded-2xl bg-black border border-[#2E3346] flex items-center justify-center text-sm text-[#9CA3AF]">
            Đang kết nối máy chủ phát phim...
          </div>
        ) : playback?.playable && activeSource ? (
          <VideoPlayer
            streamUrl={activeSource.streamUrl}
            posterUrl={film.backdropUrl || film.posterUrl}
            subtitles={playback.subtitles}
            initialTimestamp={initialT}
            theaterMode={theaterMode}
            onToggleTheater={() => setTheaterMode((v) => !v)}
            autoNext={autoNext}
            onToggleAutoNext={() => setAutoNext((v) => !v)}
            hasNextEpisode={!!nextEpisode}
            onEnded={() => {
              if (nextEpisode) {
                toast.info(`Đang tự động chuyển sang Tập ${nextEpisode.episodeNumber}...`);
                navigate(`/xem-phim/${film.slug}/${nextEpisode.id}`);
              }
            }}
            onProgress={handleProgressSync}
          />
        ) : (
          <div className="aspect-video rounded-2xl bg-[#202330] border border-[#2E3346] flex flex-col items-center justify-center p-6 text-center space-y-3">
            <AlertTriangle className="w-12 h-12 text-[#F59E0B]" />
            <h2 className="text-lg font-bold text-white">Phim đang cập nhật nguồn phát / Sắp chiếu</h2>
            <p className="text-sm text-[#9CA3AF] max-w-md">
              Hiện chưa có máy chủ phát hoạt động cho nội dung này. Vui lòng quay lại sau hoặc gửi báo lỗi để kỹ thuật viên kiểm tra.
            </p>
            <button
              onClick={() => setReportOpen(true)}
              className="rounded-xl bg-[#F5C542] text-[#191B24] font-semibold px-5 py-2 text-sm cursor-pointer"
            >
              Gửi thông báo tới kỹ thuật
            </button>
          </div>
        )}

        {/* Audio Version & Backup Streaming Server Bar */}
        {playback?.playable && (
          <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 sm:p-5 flex flex-col md:flex-row md:items-center justify-between gap-4">
            {/* Audio Versions */}
            <div className="space-y-2">
              <p className="text-xs font-semibold text-[#9CA3AF] uppercase flex items-center gap-1.5">
                <Volume2 className="w-3.5 h-3.5 text-[#F5C542]" /> Phiên bản âm thanh
              </p>
              <div className="flex flex-wrap gap-2">
                {audioVersions.map((ver) => (
                  <button
                    key={ver}
                    onClick={() => handleAudioSwitch(ver)}
                    className={`rounded-xl px-4 py-2 text-xs font-bold transition cursor-pointer ${
                      selectedAudio === ver
                        ? 'bg-[#F5C542] text-[#191B24]'
                        : 'bg-[#272B3B] text-[#D1D5DB] hover:bg-[#31364A]'
                    }`}
                  >
                    {formatAudioVersion(ver)}
                  </button>
                ))}
              </div>
            </div>

            {/* Backup Servers */}
            <div className="space-y-2">
              <p className="text-xs font-semibold text-[#9CA3AF] uppercase flex items-center gap-1.5">
                <Server className="w-3.5 h-3.5 text-[#38BDF8]" /> Chọn máy chủ phát (giữ nguyên mốc thời gian)
              </p>
              <div className="flex flex-wrap gap-2">
                {serversForAudio.map((srv) => (
                  <button
                    key={srv.id}
                    onClick={() => {
                      setSelectedSourceId(srv.id);
                      toast.info(`Đã chuyển sang ${srv.serverLabel}`);
                    }}
                    className={`rounded-xl px-3.5 py-2 text-xs font-semibold border transition cursor-pointer ${
                      activeSource?.id === srv.id
                        ? 'bg-[#F5C542]/15 border-[#F5C542] text-[#F5C542]'
                        : 'bg-[#272B3B] border-[#2E3346] text-[#D1D5DB] hover:border-[#434A63]'
                    }`}
                  >
                    {srv.serverLabel} {srv.qualityTier ? `• ${srv.qualityTier}` : ''}
                  </button>
                ))}
              </div>
            </div>
          </div>
        )}

        {/* Series Episode Selector Panel */}
        {film.format === 'SERIES' && film.seasons.length > 0 && (
          <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-4">
            <h2 className="text-base font-bold text-white">Chọn tập phim</h2>
            {film.seasons.map((season) => (
              <div key={season.id} className="space-y-2.5">
                <p className="text-xs font-semibold text-[#9CA3AF]">
                  Mùa {season.seasonNumber} {season.title ? `— ${season.title}` : ''}
                </p>
                <div className="grid grid-cols-3 sm:grid-cols-6 md:grid-cols-10 gap-2">
                  {season.episodes.map((ep) => {
                    const isActive = activeEpisode?.id === ep.id;
                    return (
                      <Link
                        key={ep.id}
                        to={`/xem-phim/${film.slug}/${ep.id}`}
                        className={`rounded-xl px-3 py-2 text-center text-xs font-bold border transition ${
                          isActive
                            ? 'bg-[#F5C542] border-[#F5C542] text-[#191B24]'
                            : 'bg-[#272B3B] border-[#2E3346] text-[#D1D5DB] hover:border-[#F5C542]'
                        }`}
                      >
                        Tập {ep.episodeNumber}
                      </Link>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Comments & Ratings below Player */}
        <CommentSection
          filmId={film.id}
          averageRating={film.averageRating}
          ratingCount={film.ratingCount}
          onRatingUpdated={() => refetchFilm()}
        />
      </div>

      <ReportIssueModal
        open={reportOpen}
        onClose={() => setReportOpen(false)}
        filmId={film.id}
        filmTitle={film.viTitle}
        episodeId={activeEpisode?.id}
        episodeLabel={activeEpisode ? `Tập ${activeEpisode.episodeNumber}: ${activeEpisode.title}` : undefined}
        streamingSourceId={activeSource?.id}
        serverLabel={activeSource?.serverLabel}
        audioVersion={activeSource?.audioVersion}
      />
    </div>
  );
};
