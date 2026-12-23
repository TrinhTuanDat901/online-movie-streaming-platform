import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Plus, Pencil, Trash2, ListVideo, X } from 'lucide-react';
import { memberService } from '../../services/memberService';
import { MovieCard } from '../../components/movie/MovieCard';
import { toast } from '../../store/toastStore';
import { getErrorMessage } from '../../utils/format';

export const WatchlistsPage: React.FC = () => {
  const [activeId, setActiveId] = useState<string | null>(null);
  const [modalMode, setModalMode] = useState<'create' | 'rename' | null>(null);
  const [targetId, setTargetId] = useState<string | null>(null);
  const [listName, setListName] = useState('');

  const { data: watchlists = [], isLoading, refetch } = useQuery({
    queryKey: ['watchlists'],
    queryFn: () => memberService.getWatchlists(),
  });

  const activeList = watchlists.find((w) => w.id === activeId) || watchlists[0];

  const handleSaveModal = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!listName.trim()) return;
    try {
      if (modalMode === 'create') {
        const created = await memberService.createWatchlist(listName.trim());
        setActiveId(created.id);
        toast.success('Đã tạo danh sách phát mới!');
      } else if (modalMode === 'rename' && targetId) {
        await memberService.renameWatchlist(targetId, listName.trim());
        toast.success('Đã đổi tên danh sách!');
      }
      setModalMode(null);
      setListName('');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleDelete = async (id: string, name: string) => {
    if (!confirm(`Bạn có chắc muốn xóa danh sách "${name}"?`)) return;
    try {
      await memberService.deleteWatchlist(id);
      if (activeId === id) setActiveId(null);
      toast.info('Đã xóa danh sách phát');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleRemoveFilm = async (watchlistId: string, filmId: string) => {
    try {
      await memberService.toggleFilmInWatchlist(watchlistId, filmId);
      toast.info('Đã xóa phim khỏi danh sách');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold text-white">Danh sách phát cá nhân</h1>
          <p className="text-xs text-[#9CA3AF] mt-1">Tạo tối đa 20 danh sách theo chủ đề riêng của bạn.</p>
        </div>
        <button
          onClick={() => {
            setModalMode('create');
            setTargetId(null);
            setListName('');
          }}
          className="inline-flex items-center gap-1.5 rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-4 py-2.5 text-xs cursor-pointer"
        >
          <Plus className="w-4 h-4" /> Tạo danh sách mới
        </button>
      </div>

      {isLoading ? (
        <div className="text-sm text-[#9CA3AF] py-12 text-center">Đang tải danh sách phát...</div>
      ) : watchlists.length === 0 ? (
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-16 text-center space-y-3">
          <ListVideo className="w-12 h-12 text-[#9CA3AF] mx-auto" />
          <h3 className="text-lg font-bold text-white">Bạn chưa có danh sách phát nào</h3>
          <p className="text-sm text-[#9CA3AF]">Tạo ngay danh sách như "Phim xem cuối tuần" hoặc "Anime hay nhất".</p>
        </div>
      ) : (
        <>
          {/* Watchlist Selector Cards */}
          <div className="flex flex-wrap gap-3">
            {watchlists.map((wl) => {
              const selected = activeList?.id === wl.id;
              return (
                <div
                  key={wl.id}
                  onClick={() => setActiveId(wl.id)}
                  className={`flex items-center gap-3 rounded-xl border px-4 py-2.5 cursor-pointer transition ${
                    selected
                      ? 'bg-[#F5C542]/14 border-[#F5C542] text-white'
                      : 'bg-[#202330] border-[#2E3346] text-[#D1D5DB] hover:border-[#434A63]'
                  }`}
                >
                  <div>
                    <p className="text-sm font-bold">{wl.name}</p>
                    <p className="text-[11px] text-[#9CA3AF]">{wl.filmCount} phim</p>
                  </div>
                  <div className="flex items-center gap-1 pl-2 border-l border-[#2E3346]">
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        setModalMode('rename');
                        setTargetId(wl.id);
                        setListName(wl.name);
                      }}
                      className="p-1 text-[#9CA3AF] hover:text-[#F5C542]"
                      title="Đổi tên"
                    >
                      <Pencil className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        handleDelete(wl.id, wl.name);
                      }}
                      className="p-1 text-[#9CA3AF] hover:text-[#EF4444]"
                      title="Xóa danh sách"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Active Watchlist Films */}
          {activeList && (
            <div className="space-y-4">
              {activeList.films.length === 0 ? (
                <div className="rounded-2xl bg-[#202330] border border-[#2E3346] py-12 text-center space-y-2">
                  <p className="text-sm text-[#9CA3AF]">Danh sách "{activeList.name}" hiện chưa có phim nào.</p>
                  <Link to="/phimhay" className="text-xs font-bold text-[#F5C542] hover:underline">
                    Khám phá phim để thêm vào danh sách →
                  </Link>
                </div>
              ) : (
                <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-4">
                  {activeList.films.map((film) => (
                    <div key={film.id} className="flex flex-col gap-2">
                      <MovieCard film={film} />
                      <button
                        onClick={() => handleRemoveFilm(activeList.id, film.id)}
                        className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#202330] hover:bg-[#EF4444]/15 border border-[#2E3346] hover:border-[#EF4444]/50 py-1.5 text-xs font-medium text-[#9CA3AF] hover:text-[#EF4444] transition cursor-pointer"
                      >
                        <X className="w-3.5 h-3.5" /> Xóa khỏi danh sách
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </>
      )}

      {/* Create / Rename Modal */}
      {modalMode && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/75 p-4">
          <form
            onSubmit={handleSaveModal}
            className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4 shadow-2xl"
          >
            <h3 className="text-lg font-bold text-white">
              {modalMode === 'create' ? 'Tạo danh sách phát mới' : 'Đổi tên danh sách phát'}
            </h3>
            <input
              type="text"
              required
              maxLength={60}
              value={listName}
              onChange={(e) => setListName(e.target.value)}
              placeholder="Nhập tên danh sách (1–60 ký tự)..."
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-4 py-2.5 text-sm text-white outline-none"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setModalMode(null)}
                className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs font-semibold text-[#D1D5DB] cursor-pointer"
              >
                Hủy
              </button>
              <button
                type="submit"
                className="rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] px-5 py-2 text-xs font-bold text-[#191B24] cursor-pointer"
              >
                Lưu
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
