import React, { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import {
  Plus,
  Search,
  Pencil,
  Trash2,
  Eye,
  EyeOff,
  Tv,
  Server,
  Upload,
  X,
  AlertTriangle,
} from 'lucide-react';
import { staffService } from '../../services/staffService';
import { catalogService } from '../../services/catalogService';
import { AudioVersion, FilmFormat, FilmSummary, ReleaseStatus, Visibility } from '../../types';
import { AGE_RATING_OPTIONS, formatAgeRating, formatAudioVersion, formatVisibility, getErrorMessage, toSlug } from '../../utils/format';
import { toast } from '../../store/toastStore';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';

export const StaffFilmsPage: React.FC = () => {
  const [keyword, setKeyword] = useState('');
  const [formatFilter, setFormatFilter] = useState('');
  const [visFilter, setVisFilter] = useState('');
  const pagination = useCursorPagination(true);

  // Create/Edit Film modal
  const [filmModalOpen, setFilmModalOpen] = useState(false);
  const [editingFilmId, setEditingFilmId] = useState<string | null>(null);
  const [viTitle, setViTitle] = useState('');
  const [originalTitle, setOriginalTitle] = useState('');
  const [slug, setSlug] = useState('');
  const [format, setFormat] = useState<FilmFormat>('MOVIE');
  const [releaseStatus, setReleaseStatus] = useState<ReleaseStatus>('COMPLETED');
  const [visibility, setVisibility] = useState<Visibility>('PUBLISHED');
  const [releaseYear, setReleaseYear] = useState<number>(2026);
  const [durationMinutes, setDurationMinutes] = useState<number>(115);
  const [totalPlannedEpisodes, setTotalPlannedEpisodes] = useState<number>(16);
  const [ageRating, setAgeRating] = useState('13+');
  const [qualityBadge, setQualityBadge] = useState('4K');
  const [synopsis, setSynopsis] = useState('');
  const [posterUrl, setPosterUrl] = useState('/seed-media/saigon-noir.jpg');
  const [backdropUrl, setBackdropUrl] = useState('/seed-media/saigon-noir.jpg');
  const [trailerUrl, setTrailerUrl] = useState('');
  const [genreIds, setGenreIds] = useState<string[]>([]);
  const [countryIds, setCountryIds] = useState<string[]>([]);
  const [topicIds, setTopicIds] = useState<string[]>([]);
  const [posterFile, setPosterFile] = useState<File | null>(null);
  const [backdropFile, setBackdropFile] = useState<File | null>(null);

  // Seasons & Episodes Drawer
  const [seasonsFilm, setSeasonsFilm] = useState<FilmSummary | null>(null);
  const [seasonNum, setSeasonNum] = useState(1);
  const [seasonTitle, setSeasonTitle] = useState('');
  const [activeSeasonId, setActiveSeasonId] = useState<string>('');
  const [epNum, setEpNum] = useState(1);
  const [epTitle, setEpTitle] = useState('');
  const [epDur, setEpDur] = useState(45);

  // Streaming Sources & Subtitles Modal
  const [mediaTarget, setMediaTarget] = useState<{ filmId: string; episodeId?: string; label: string } | null>(null);
  const [srcAudio, setSrcAudio] = useState<AudioVersion>('VIETSUB');
  const [srcLabel, setSrcLabel] = useState('Server #1 (HLS)');
  const [srcUrl, setSrcUrl] = useState('https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8');
  const [srcQuality, setSrcQuality] = useState('4K');
  const [srcPriority, setSrcPriority] = useState(1);
  const [subLang, setSubLang] = useState('Tiếng Việt');
  const [subFile, setSubFile] = useState<File | null>(null);

  const { data: filmsPage, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['staff-films', keyword, formatFilter, visFilter, pagination.cursor, pagination.direction],
    queryFn: () =>
      staffService.listFilms({
        keyword,
        format: formatFilter,
        visibility: visFilter,
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  });

  const { data: taxonomies } = useQuery({
    queryKey: ['taxonomies'],
    queryFn: () => catalogService.getTaxonomies(),
  });

  const { data: seasons = [], refetch: refetchSeasons } = useQuery({
    queryKey: ['staff-seasons', seasonsFilm?.id],
    queryFn: () => staffService.getSeasons(seasonsFilm!.id),
    enabled: !!seasonsFilm,
  });

  const { data: mediaData, refetch: refetchMedia } = useQuery({
    queryKey: ['staff-media', mediaTarget?.filmId, mediaTarget?.episodeId],
    queryFn: () => staffService.getMedia(mediaTarget!.filmId, mediaTarget!.episodeId),
    enabled: !!mediaTarget,
  });

  const openCreateFilm = () => {
    setEditingFilmId(null);
    setViTitle(''); setOriginalTitle(''); setSlug('');
    setFormat('MOVIE'); setReleaseStatus('COMPLETED'); setVisibility('DRAFT');
    setReleaseYear(2026); setDurationMinutes(115); setTotalPlannedEpisodes(16);
    setAgeRating('13+'); setQualityBadge('4K'); setSynopsis('');
    setPosterUrl('/seed-media/saigon-noir.jpg'); setBackdropUrl('/seed-media/saigon-noir.jpg');
    setTrailerUrl(''); setGenreIds([]); setCountryIds([]); setTopicIds([]);
    setPosterFile(null); setBackdropFile(null);
    setFilmModalOpen(true);
  };

  const openEditFilm = async (film: FilmSummary) => {
    try {
      const full = await staffService.getFilm(film.id);
      setEditingFilmId(full.id);
      setViTitle(full.viTitle);
      setOriginalTitle(full.originalTitle || '');
      setSlug(full.slug);
      setFormat(full.format);
      setReleaseStatus(full.releaseStatus);
      setVisibility(full.visibility);
      setReleaseYear(full.releaseYear || 2026);
      setDurationMinutes(full.durationMinutes || 110);
      setTotalPlannedEpisodes(full.totalPlannedEpisodes || 16);
      setAgeRating(formatAgeRating(full.ageRating) || '13+');
      setQualityBadge(full.qualityBadge || '4K');
      setSynopsis(full.synopsis || '');
      setPosterUrl(full.posterUrl || '');
      setBackdropUrl(full.backdropUrl || '');
      setTrailerUrl(full.trailerUrl || '');
      setGenreIds(full.genres.map((g) => g.id));
      setCountryIds(full.countries.map((c) => c.id));
      setTopicIds(full.topics.map((t) => t.id));
      setPosterFile(null); setBackdropFile(null);
      setFilmModalOpen(true);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleSaveFilm = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await staffService.saveFilm(
        editingFilmId,
        {
          viTitle: viTitle.trim(),
          originalTitle: originalTitle.trim() || null,
          slug: slug.trim(),
          format,
          releaseStatus,
          visibility,
          releaseYear: Number(releaseYear),
          durationMinutes: Number(durationMinutes),
          totalPlannedEpisodes: format === 'SERIES' ? Number(totalPlannedEpisodes) : null,
          ageRating,
          qualityBadge,
          synopsis,
          posterUrl,
          backdropUrl,
          trailerUrl: trailerUrl.trim() || null,
          genreIds,
          countryIds,
          topicIds,
        },
        posterFile,
        backdropFile
      );
      toast.success(editingFilmId ? 'Cập nhật phim thành công & đồng bộ Search/Cache!' : 'Đã tạo phim mới thành công!');
      setFilmModalOpen(false);
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleTogglePublish = async (f: FilmSummary) => {
    const next = f.visibility === 'PUBLISHED' ? 'HIDDEN' : 'PUBLISHED';
    try {
      await staffService.publishFilm(f.id, next);
      toast.success(next === 'PUBLISHED' ? 'Đã xuất bản phim lên danh mục công khai!' : 'Đã ẩn phim khỏi danh mục công khai');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleArchive = async (f: FilmSummary) => {
    if (!confirm(`Xóa mềm (Lưu trữ) phim "${f.viTitle}"? Lịch sử xem & Audit Log vẫn được bảo toàn.`)) return;
    try {
      await staffService.archiveFilm(f.id);
      toast.info('Đã lưu trữ bộ phim');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleAddSeason = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!seasonsFilm) return;
    try {
      const s = await staffService.saveSeason(seasonsFilm.id, {
        seasonNumber: Number(seasonNum),
        title: seasonTitle.trim() || `Mùa ${seasonNum}`,
        releaseYear: 2026,
      });
      setActiveSeasonId(s.id);
      setSeasonTitle('');
      toast.success(`Đã thêm Mùa ${s.seasonNumber}`);
      refetchSeasons();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleAddEpisode = async (e: React.FormEvent) => {
    e.preventDefault();
    const sid = activeSeasonId || seasons[0]?.id;
    if (!sid) return toast.warning('Hãy tạo ít nhất một Mùa trước');
    try {
      await staffService.saveEpisode(sid, {
        episodeNumber: Number(epNum),
        title: epTitle.trim() || `Tập ${epNum}`,
        durationMinutes: Number(epDur),
        status: 'PUBLISHED',
      });
      setEpNum((n) => n + 1);
      setEpTitle('');
      toast.success('Đã thêm tập phim mới & cập nhật tiến độ bộ phim!');
      refetchSeasons();
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleAddSource = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!mediaTarget) return;
    try {
      await staffService.saveStreamingSource({
        filmId: mediaTarget.episodeId ? null : mediaTarget.filmId,
        episodeId: mediaTarget.episodeId || null,
        audioVersion: srcAudio,
        serverLabel: srcLabel.trim(),
        streamUrl: srcUrl.trim(),
        qualityTier: srcQuality,
        priorityOrder: Number(srcPriority),
        isActive: true,
      });
      toast.success('Đã thêm nguồn phát mới!');
      refetchMedia();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleUploadSubtitle = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!mediaTarget || !subFile) return toast.warning('Chọn tệp .vtt hoặc .srt');
    try {
      await staffService.uploadSubtitle({
        filmId: mediaTarget.episodeId ? undefined : mediaTarget.filmId,
        episodeId: mediaTarget.episodeId,
        languageLabel: subLang,
        isDefault: true,
        file: subFile,
      });
      setSubFile(null);
      toast.success('Đã tải phụ đề lên Object Storage!');
      refetchMedia();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const toggleId = (list: string[], id: string, setter: (v: string[]) => void) => {
    setter(list.includes(id) ? list.filter((x) => x !== id) : [...list, id]);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-white">Quản lý Phim, Tập phim & Nguồn phát</h1>
          <p className="text-xs text-[#9CA3AF] mt-1">CRUD kho phim, quản lý mùa/tập, gắn server HLS/MP4, tải phụ đề .vtt/.srt và đồng bộ Search Engine.</p>
        </div>
        <button
          onClick={openCreateFilm}
          className="inline-flex items-center gap-2 rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-4 py-2.5 text-xs cursor-pointer"
        >
          <Plus className="w-4 h-4" /> Thêm phim mới
        </button>
      </div>

      {/* Filters */}
      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-[220px]">
          <Search className="w-4 h-4 text-[#9CA3AF] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={keyword}
            onChange={(e) => { setKeyword(e.target.value); pagination.reset(); }}
            placeholder="Tìm theo tên phim hoặc slug..."
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] pl-10 pr-4 py-2 text-sm text-white outline-none"
          />
        </div>
        <select value={formatFilter} onChange={(e) => { setFormatFilter(e.target.value); pagination.reset(); }}
          className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white">
          <option value="">Tất cả định dạng</option>
          <option value="MOVIE">Phim lẻ (MOVIE)</option>
          <option value="SERIES">Phim bộ (SERIES)</option>
        </select>
        <select value={visFilter} onChange={(e) => { setVisFilter(e.target.value); pagination.reset(); }}
          className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white">
          <option value="">Tất cả trạng thái</option>
          <option value="PUBLISHED">Đã xuất bản</option>
          <option value="DRAFT">Bản nháp</option>
          <option value="HIDDEN">Đang ẩn</option>
        </select>
      </div>

      {/* Catalog Table */}
      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="bg-[#272B3B] text-[11px] uppercase text-[#9CA3AF]">
            <tr>
              <th className="px-4 py-3">Phim</th>
              <th className="px-4 py-3">Định dạng</th>
              <th className="px-4 py-3">Tiến độ</th>
              <th className="px-4 py-3">Hiển thị</th>
              <th className="px-4 py-3">Điểm / Lượt xem</th>
              <th className="px-4 py-3 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#2E3346]">
            {isLoading ? (
              <tr><td colSpan={6} className="px-4 py-8 text-center text-[#9CA3AF]">Đang tải kho phim...</td></tr>
            ) : (
              filmsPage?.items.map((f) => (
                <tr key={f.id} className="hover:bg-[#272B3B]/40">
                  <td className="px-4 py-3">
                    <div className="flex items-center gap-3">
                      <img src={f.posterUrl || '/seed-media/saigon-noir.jpg'} alt={f.viTitle}
                        className="w-10 h-14 rounded-lg object-cover bg-[#191B24] shrink-0" />
                      <div className="min-w-0">
                        <p className="font-bold text-white truncate max-w-[240px]">{f.viTitle}</p>
                        <p className="text-xs text-[#9CA3AF] truncate max-w-[240px]">/{f.slug}</p>
                      </div>
                    </div>
                  </td>
                  <td className="px-4 py-3 text-xs font-semibold text-[#D1D5DB]">
                    {f.format === 'SERIES' ? 'Phim bộ' : 'Phim lẻ'} • {f.qualityBadge}
                  </td>
                  <td className="px-4 py-3 text-xs text-[#F5C542] font-semibold">{f.episodeProgressBadge}</td>
                  <td className="px-4 py-3">
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                        f.visibility === 'PUBLISHED'
                          ? 'bg-[#22C55E]/15 text-[#22C55E]'
                          : f.visibility === 'DRAFT'
                            ? 'bg-[#38BDF8]/15 text-[#38BDF8]'
                            : 'bg-[#9CA3AF]/15 text-[#9CA3AF]'
                      }`}
                    >
                      {formatVisibility(f.visibility)}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-xs text-[#D1D5DB]">
                    ★ {Number(f.averageRating || 0).toFixed(1)} • {f.viewCount.toLocaleString('vi-VN')}
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex items-center justify-end gap-1.5">
                      <button onClick={() => openEditFilm(f)} className="p-1.5 rounded-lg bg-[#272B3B] hover:text-[#F5C542] cursor-pointer" title="Sửa phim">
                        <Pencil className="w-4 h-4" />
                      </button>
                      {f.format === 'SERIES' ? (
                        <button
                          onClick={() => { setSeasonsFilm(f); setActiveSeasonId(''); }}
                          className="p-1.5 rounded-lg bg-[#272B3B] hover:text-[#38BDF8] cursor-pointer"
                          title="Quản lý Mùa & Tập phim"
                        >
                          <Tv className="w-4 h-4" />
                        </button>
                      ) : (
                        <button
                          onClick={() => setMediaTarget({ filmId: f.id, label: f.viTitle })}
                          className="p-1.5 rounded-lg bg-[#272B3B] hover:text-[#F5C542] cursor-pointer"
                          title="Nguồn phát & Phụ đề"
                        >
                          <Server className="w-4 h-4" />
                        </button>
                      )}
                      <button
                        onClick={() => handleTogglePublish(f)}
                        className="p-1.5 rounded-lg bg-[#272B3B] hover:text-[#22C55E] cursor-pointer"
                        title={f.visibility === 'PUBLISHED' ? 'Ẩn phim' : 'Xuất bản phim'}
                      >
                        {f.visibility === 'PUBLISHED' ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                      </button>
                      <button onClick={() => handleArchive(f)} className="p-1.5 rounded-lg bg-[#272B3B] text-[#EF4444] cursor-pointer" title="Lưu trữ / Xóa mềm">
                        <Trash2 className="w-4 h-4" />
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
        hasPrevious={Boolean(filmsPage?.hasPrevious)}
        hasNext={Boolean(filmsPage?.hasNext)}
        isFetching={isFetching}
        itemCount={filmsPage?.items.length ?? 0}
        itemLabel="phim"
        onPrev={() => pagination.goPrev(filmsPage?.prevCursor ?? null)}
        onNext={() => pagination.goNext(filmsPage?.nextCursor ?? null)}
      />

      {/* Create/Edit Film Modal */}
      {filmModalOpen && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/80 p-4">
          <form onSubmit={handleSaveFilm} className="w-full max-w-3xl rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-[#2E3346] pb-3">
              <h3 className="text-lg font-bold text-white">{editingFilmId ? 'Chỉnh sửa phim' : 'Thêm phim mới'}</h3>
              <button type="button" onClick={() => setFilmModalOpen(false)} className="text-[#9CA3AF] hover:text-white"><X className="w-5 h-5" /></button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs text-[#D1D5DB] mb-1">Tên phim tiếng Việt *</label>
                <input required value={viTitle} onChange={(e) => { setViTitle(e.target.value); if (!editingFilmId) setSlug(toSlug(e.target.value)); }}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
              </div>
              <div>
                <label className="block text-xs text-[#D1D5DB] mb-1">Tên gốc</label>
                <input value={originalTitle} onChange={(e) => setOriginalTitle(e.target.value)}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
              </div>
              <div>
                <label className="block text-xs text-[#D1D5DB] mb-1">URL Slug (^[a-z0-9-]+$) *</label>
                <input required pattern="^[a-z0-9-]+$" value={slug} onChange={(e) => setSlug(e.target.value)}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
              </div>
              <div className="grid grid-cols-3 gap-2">
                <div>
                  <label className="block text-xs text-[#D1D5DB] mb-1">Loại</label>
                  <select value={format} onChange={(e) => setFormat(e.target.value as FilmFormat)}
                    className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-2 py-2 text-xs text-white">
                    <option value="MOVIE">Phim lẻ</option>
                    <option value="SERIES">Phim bộ</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs text-[#D1D5DB] mb-1">Trạng thái</label>
                  <select value={releaseStatus} onChange={(e) => setReleaseStatus(e.target.value as ReleaseStatus)}
                    className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-2 py-2 text-xs text-white">
                    <option value="UPCOMING">Sắp chiếu</option>
                    <option value="ONGOING">Đang chiếu</option>
                    <option value="COMPLETED">Hoàn tất</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs text-[#D1D5DB] mb-1">Hiển thị</label>
                  <select value={visibility} onChange={(e) => setVisibility(e.target.value as Visibility)}
                    className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-2 py-2 text-xs text-white">
                    <option value="DRAFT">Nháp</option>
                    <option value="PUBLISHED">Xuất bản</option>
                    <option value="HIDDEN">Ẩn</option>
                  </select>
                </div>
              </div>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
              <div>
                <label className="block text-xs text-[#D1D5DB] mb-1">Năm SX</label>
                <input type="number" min={1900} max={2100} value={releaseYear} onChange={(e) => setReleaseYear(Number(e.target.value))}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
              </div>
              <div>
                <label className="block text-xs text-[#D1D5DB] mb-1">Thời lượng (phút)</label>
                <input type="number" min={1} value={durationMinutes} onChange={(e) => setDurationMinutes(Number(e.target.value))}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
              </div>
              {format === 'SERIES' && (
                <div>
                  <label className="block text-xs text-[#D1D5DB] mb-1">Tổng số tập</label>
                  <input type="number" min={1} value={totalPlannedEpisodes} onChange={(e) => setTotalPlannedEpisodes(Number(e.target.value))}
                    className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
                </div>
              )}
              <div>
                <label className="block text-xs text-[#D1D5DB] mb-1">Chất lượng</label>
                <input value={qualityBadge} onChange={(e) => setQualityBadge(e.target.value)}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
              </div>
              <div>
                <label className="block text-xs text-[#D1D5DB] mb-1">Phân loại tuổi</label>
                <select value={ageRating} onChange={(e) => setAgeRating(e.target.value)}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white">
                  {AGE_RATING_OPTIONS.map((opt) => (
                    <option key={opt.value} value={opt.value}>{opt.label}</option>
                  ))}
                </select>
              </div>
            </div>

            <div>
              <label className="block text-xs text-[#D1D5DB] mb-1">Tóm tắt nội dung</label>
              <textarea rows={3} value={synopsis} onChange={(e) => setSynopsis(e.target.value)}
                className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div className="space-y-1.5">
                <label className="block text-xs text-[#D1D5DB]">Poster URL / Tải tệp</label>
                <input value={posterUrl} onChange={(e) => setPosterUrl(e.target.value)}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-1.5 text-xs text-white" />
                <input type="file" accept="image/*" onChange={(e) => setPosterFile(e.target.files?.[0] || null)} className="text-xs text-[#9CA3AF]" />
              </div>
              <div className="space-y-1.5">
                <label className="block text-xs text-[#D1D5DB]">Backdrop URL / Tải tệp</label>
                <input value={backdropUrl} onChange={(e) => setBackdropUrl(e.target.value)}
                  className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-1.5 text-xs text-white" />
                <input type="file" accept="image/*" onChange={(e) => setBackdropFile(e.target.files?.[0] || null)} className="text-xs text-[#9CA3AF]" />
              </div>
            </div>

            {/* Taxonomy Pickers */}
            {taxonomies && (
              <div className="space-y-3 border-t border-[#2E3346] pt-3">
                <div>
                  <p className="text-xs font-semibold text-[#9CA3AF] mb-1.5">Thể loại</p>
                  <div className="flex flex-wrap gap-1.5">
                    {taxonomies.genres.map((g) => (
                      <button type="button" key={g.id} onClick={() => toggleId(genreIds, g.id, setGenreIds)}
                        className={`rounded-lg px-2.5 py-1 text-xs border cursor-pointer ${genreIds.includes(g.id) ? 'bg-[#F5C542]/15 border-[#F5C542] text-[#F5C542]' : 'bg-[#191B24] border-[#2E3346] text-[#9CA3AF]'}`}>
                        {g.name}
                      </button>
                    ))}
                  </div>
                </div>
                <div>
                  <p className="text-xs font-semibold text-[#9CA3AF] mb-1.5">Quốc gia</p>
                  <div className="flex flex-wrap gap-1.5">
                    {taxonomies.countries.map((c) => (
                      <button type="button" key={c.id} onClick={() => toggleId(countryIds, c.id, setCountryIds)}
                        className={`rounded-lg px-2.5 py-1 text-xs border cursor-pointer ${countryIds.includes(c.id) ? 'bg-[#F5C542]/15 border-[#F5C542] text-[#F5C542]' : 'bg-[#191B24] border-[#2E3346] text-[#9CA3AF]'}`}>
                        {c.name}
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            )}

            <div className="flex justify-end gap-2 pt-3 border-t border-[#2E3346]">
              <button type="button" onClick={() => setFilmModalOpen(false)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB] cursor-pointer">Hủy</button>
              <button type="submit" className="rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-6 py-2 text-xs cursor-pointer">Lưu phim</button>
            </div>
          </form>
        </div>
      )}

      {/* Seasons & Episodes Manager Modal (Screen 4.5) */}
      {seasonsFilm && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/80 p-4">
          <div className="w-full max-w-3xl rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-5 max-h-[88vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-[#2E3346] pb-3">
              <div>
                <h3 className="text-lg font-bold text-white">Quản lý Mùa & Tập phim — {seasonsFilm.viTitle}</h3>
                <span className="inline-block mt-1 rounded-md bg-[#F5C542]/15 text-[#F5C542] px-2 py-0.5 text-xs font-bold">
                  {seasonsFilm.episodeProgressBadge}
                </span>
              </div>
              <button onClick={() => setSeasonsFilm(null)} className="text-[#9CA3AF] hover:text-white"><X className="w-5 h-5" /></button>
            </div>

            {/* Add Season */}
            <form onSubmit={handleAddSeason} className="flex flex-wrap gap-2 items-end bg-[#191B24] p-3.5 rounded-xl border border-[#2E3346]">
              <div>
                <label className="block text-[11px] text-[#9CA3AF] mb-1">Số mùa</label>
                <input type="number" min={1} value={seasonNum} onChange={(e) => setSeasonNum(Number(e.target.value))}
                  className="w-20 rounded-lg bg-[#202330] border border-[#2E3346] px-2.5 py-1.5 text-xs text-white" />
              </div>
              <div className="flex-1 min-w-[160px]">
                <label className="block text-[11px] text-[#9CA3AF] mb-1">Tên mùa</label>
                <input value={seasonTitle} onChange={(e) => setSeasonTitle(e.target.value)} placeholder="VD: Phần 2: Huyết Chiến"
                  className="w-full rounded-lg bg-[#202330] border border-[#2E3346] px-3 py-1.5 text-xs text-white" />
              </div>
              <button type="submit" className="rounded-lg bg-[#F5C542] text-[#191B24] font-bold px-4 py-1.5 text-xs cursor-pointer">
                + Thêm mùa
              </button>
            </form>

            {/* Season Tabs */}
            <div className="flex flex-wrap gap-2">
              {seasons.map((s) => {
                const active = (activeSeasonId || seasons[0]?.id) === s.id;
                return (
                  <button
                    key={s.id}
                    onClick={() => setActiveSeasonId(s.id)}
                    className={`rounded-xl px-4 py-2 text-xs font-bold cursor-pointer ${
                      active ? 'bg-[#F5C542] text-[#191B24]' : 'bg-[#272B3B] text-[#D1D5DB]'
                    }`}
                  >
                    Mùa {s.seasonNumber} ({s.episodes.length} tập)
                  </button>
                );
              })}
            </div>

            {/* Add Episode */}
            {seasons.length > 0 && (
              <form onSubmit={handleAddEpisode} className="flex flex-wrap gap-2 items-end bg-[#191B24] p-3.5 rounded-xl border border-[#2E3346]">
                <div>
                  <label className="block text-[11px] text-[#9CA3AF] mb-1">Tập số</label>
                  <input type="number" min={1} value={epNum} onChange={(e) => setEpNum(Number(e.target.value))}
                    className="w-20 rounded-lg bg-[#202330] border border-[#2E3346] px-2.5 py-1.5 text-xs text-white" />
                </div>
                <div className="flex-1 min-w-[160px]">
                  <label className="block text-[11px] text-[#9CA3AF] mb-1">Tiêu đề tập</label>
                  <input required value={epTitle} onChange={(e) => setEpTitle(e.target.value)} placeholder="VD: Trận chiến cuối cùng"
                    className="w-full rounded-lg bg-[#202330] border border-[#2E3346] px-3 py-1.5 text-xs text-white" />
                </div>
                <div>
                  <label className="block text-[11px] text-[#9CA3AF] mb-1">Phút</label>
                  <input type="number" min={1} value={epDur} onChange={(e) => setEpDur(Number(e.target.value))}
                    className="w-20 rounded-lg bg-[#202330] border border-[#2E3346] px-2.5 py-1.5 text-xs text-white" />
                </div>
                <button type="submit" className="rounded-lg bg-[#F5C542] text-[#191B24] font-bold px-4 py-1.5 text-xs cursor-pointer">
                  + Thêm tập
                </button>
              </form>
            )}

            {/* Episode Rows */}
            {(seasons.find((s) => s.id === (activeSeasonId || seasons[0]?.id))?.episodes || []).map((ep) => (
              <div key={ep.id} className="flex items-center justify-between rounded-xl bg-[#191B24] border border-[#2E3346] px-4 py-3 text-xs">
                <div>
                  <p className="font-bold text-white">Tập {ep.episodeNumber}: {ep.title}</p>
                  <p className="text-[#9CA3AF] mt-0.5">{ep.durationMinutes} phút • {ep.activeServerCount} server hoạt động</p>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    onClick={() => setMediaTarget({ filmId: seasonsFilm.id, episodeId: ep.id, label: `${seasonsFilm.viTitle} — Tập ${ep.episodeNumber}` })}
                    className="rounded-lg bg-[#F5C542]/15 text-[#F5C542] px-3 py-1.5 font-semibold cursor-pointer"
                  >
                    Nguồn phát & Phụ đề
                  </button>
                  <button
                    onClick={async () => {
                      await staffService.deleteEpisode(ep.id);
                      toast.info('Đã xóa tập phim');
                      refetchSeasons();
                    }}
                    className="p-1.5 rounded-lg bg-[#272B3B] text-[#EF4444] cursor-pointer"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Streaming Sources & Subtitles Panel (Screen 4.6) */}
      {mediaTarget && (
        <div className="fixed inset-0 z-[95] flex items-center justify-center bg-black/80 p-4">
          <div className="w-full max-w-3xl rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-5 max-h-[88vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-[#2E3346] pb-3">
              <h3 className="text-lg font-bold text-white">Nguồn phát & Phụ đề — {mediaTarget.label}</h3>
              <button onClick={() => setMediaTarget(null)} className="text-[#9CA3AF] hover:text-white"><X className="w-5 h-5" /></button>
            </div>

            {mediaData && !mediaData.playable && (
              <div className="flex items-center gap-2 rounded-xl bg-[#F59E0B]/15 border border-[#F59E0B]/40 p-3 text-xs text-[#F59E0B]">
                <AlertTriangle className="w-4 h-4 shrink-0" />
                Cảnh báo (BR-CM-03): Nội dung này chưa có nguồn phát nào đang hoạt động — sẽ hiển thị "Sắp chiếu / Trailer Only".
              </div>
            )}

            {/* Add Source Form */}
            <form onSubmit={handleAddSource} className="grid grid-cols-1 sm:grid-cols-6 gap-2.5 bg-[#191B24] p-4 rounded-xl border border-[#2E3346]">
              <select value={srcAudio} onChange={(e) => setSrcAudio(e.target.value as AudioVersion)}
                className="sm:col-span-2 rounded-lg bg-[#202330] border border-[#2E3346] px-2.5 py-2 text-xs text-white">
                <option value="VIETSUB">Vietsub</option>
                <option value="THUYET_MINH">Thuyết minh</option>
                <option value="LONG_TIENG">Lồng tiếng</option>
              </select>
              <input required placeholder="Tên server (VD: Server #1)" value={srcLabel} onChange={(e) => setSrcLabel(e.target.value)}
                className="sm:col-span-2 rounded-lg bg-[#202330] border border-[#2E3346] px-3 py-2 text-xs text-white" />
              <input placeholder="Chất lượng (4K/1080p)" value={srcQuality} onChange={(e) => setSrcQuality(e.target.value)}
                className="rounded-lg bg-[#202330] border border-[#2E3346] px-3 py-2 text-xs text-white" />
              <input type="number" min={1} value={srcPriority} onChange={(e) => setSrcPriority(Number(e.target.value))} title="Thứ tự ưu tiên"
                className="rounded-lg bg-[#202330] border border-[#2E3346] px-2.5 py-2 text-xs text-white" />
              <input required placeholder="HTTPS Stream URL (.m3u8 hoặc .mp4)" value={srcUrl} onChange={(e) => setSrcUrl(e.target.value)}
                className="sm:col-span-4 rounded-lg bg-[#202330] border border-[#2E3346] px-3 py-2 text-xs text-white" />
              <button type="submit" className="sm:col-span-2 rounded-lg bg-[#F5C542] text-[#191B24] font-bold py-2 text-xs cursor-pointer">
                + Thêm nguồn phát
              </button>
            </form>

            {/* Sources List */}
            <div className="space-y-2">
              <p className="text-xs font-bold uppercase text-[#9CA3AF]">Danh sách nguồn phát ({mediaData?.sources.length || 0})</p>
              {mediaData?.sources.map((s) => (
                <div key={s.id} className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-[#191B24] border border-[#2E3346] px-4 py-2.5 text-xs">
                  <div className="min-w-0 flex-1">
                    <span className="rounded bg-[#38BDF8]/15 text-[#38BDF8] px-2 py-0.5 font-bold mr-2">
                      {formatAudioVersion(s.audioVersion)}
                    </span>
                    <span className="font-bold text-white">{s.serverLabel}</span>
                    <span className="text-[#F5C542] ml-2">#{s.priorityOrder} • {s.qualityTier}</span>
                    <p className="text-[11px] text-[#9CA3AF] truncate mt-0.5">{s.streamUrl}</p>
                  </div>
                  <button
                    onClick={async () => {
                      await staffService.deleteStreamingSource(s.id);
                      toast.info('Đã xóa nguồn phát');
                      refetchMedia();
                    }}
                    className="p-1.5 rounded-lg bg-[#272B3B] text-[#EF4444] cursor-pointer"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))}
            </div>

            {/* Subtitles Uploader */}
            <div className="border-t border-[#2E3346] pt-4 space-y-3">
              <p className="text-xs font-bold uppercase text-[#9CA3AF]">Phụ đề (.vtt / .srt UTF-8 tối đa 5 MB)</p>
              <form onSubmit={handleUploadSubtitle} className="flex flex-wrap items-center gap-2 bg-[#191B24] p-3.5 rounded-xl border border-dashed border-[#2E3346]">
                <input value={subLang} onChange={(e) => setSubLang(e.target.value)} placeholder="Ngôn ngữ (Tiếng Việt)"
                  className="rounded-lg bg-[#202330] border border-[#2E3346] px-3 py-1.5 text-xs text-white" />
                <input type="file" accept=".vtt,.srt" onChange={(e) => setSubFile(e.target.files?.[0] || null)} className="text-xs text-[#D1D5DB] flex-1" />
                <button type="submit" className="inline-flex items-center gap-1.5 rounded-lg bg-[#F5C542] text-[#191B24] font-bold px-4 py-1.5 text-xs cursor-pointer">
                  <Upload className="w-3.5 h-3.5" /> Tải phụ đề
                </button>
              </form>

              <div className="space-y-1.5">
                {mediaData?.subtitles.map((sub) => (
                  <div key={sub.id} className="flex items-center justify-between rounded-lg bg-[#191B24] px-3.5 py-2 text-xs">
                    <span>
                      <strong className="text-white">{sub.languageLabel}</strong>{' '}
                      <span className="text-[#F5C542]">({sub.format})</span>
                      {sub.isDefault && <span className="ml-2 text-[#22C55E]">• Mặc định</span>}
                    </span>
                    <button
                      onClick={async () => {
                        await staffService.deleteSubtitle(sub.id);
                        toast.info('Đã xóa phụ đề');
                        refetchMedia();
                      }}
                      className="text-[#EF4444] hover:underline cursor-pointer"
                    >
                      Xóa
                    </button>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
