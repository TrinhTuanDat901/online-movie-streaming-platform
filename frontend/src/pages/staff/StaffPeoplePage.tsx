import React, { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Plus, Search, Trash2, Link2, X } from 'lucide-react';
import { staffService } from '../../services/staffService';
import { Person, PersonRoleType } from '../../types';
import { getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';
import { CursorPaginationBar } from '../../components/common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';

export const StaffPeoplePage: React.FC = () => {
  const [keyword, setKeyword] = useState('');
  const pagination = useCursorPagination(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [fullName, setFullName] = useState('');
  const [originalName, setOriginalName] = useState('');
  const [roleType, setRoleType] = useState<PersonRoleType>('ACTOR');
  const [nationality, setNationality] = useState('Việt Nam');
  const [biography, setBiography] = useState('');
  const [portraitFile, setPortraitFile] = useState<File | null>(null);

  const [creditTarget, setCreditTarget] = useState<Person | null>(null);
  const [creditFilmId, setCreditFilmId] = useState('');
  const [creditRole, setCreditRole] = useState<'ACTOR' | 'DIRECTOR'>('ACTOR');
  const [characterName, setCharacterName] = useState('');

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['staff-people', keyword, pagination.cursor, pagination.direction],
    queryFn: () =>
      staffService.listPeople({
        keyword,
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  });

  const { data: filmsPage } = useQuery({
    queryKey: ['staff-films-credits'],
    queryFn: () => staffService.listFilms({ size: 50 }),
    enabled: !!creditTarget,
  });

  const handleSavePerson = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await staffService.savePerson(
        null,
        { fullName: fullName.trim(), originalName: originalName.trim() || null, roleType, nationality, biography },
        portraitFile
      );
      setModalOpen(false);
      setFullName(''); setOriginalName(''); setBiography(''); setPortraitFile(null);
      toast.success('Đã lưu hồ sơ diễn viên / đạo diễn & đồng bộ Search Engine!');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleAssignCredit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!creditTarget || !creditFilmId) return;
    try {
      await staffService.linkCredits(creditTarget.id, [
        { filmId: creditFilmId, role: creditRole, characterName: characterName.trim() || undefined, billingOrder: 1 },
      ]);
      toast.success(`Đã gắn phim cho ${creditTarget.fullName}`);
      setCreditTarget(null);
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-white">Quản lý Diễn viên & Đạo diễn</h1>
          <p className="text-xs text-[#9CA3AF] mt-1">Quản lý hồ sơ nghệ sĩ, ảnh chân dung và liên kết phim (film_credits).</p>
        </div>
        <button
          onClick={() => setModalOpen(true)}
          className="inline-flex items-center gap-2 rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-bold px-4 py-2.5 text-xs cursor-pointer"
        >
          <Plus className="w-4 h-4" /> Thêm diễn viên / đạo diễn
        </button>
      </div>

      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4">
        <div className="relative max-w-md">
          <Search className="w-4 h-4 text-[#9CA3AF] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            value={keyword}
            onChange={(e) => { setKeyword(e.target.value); pagination.reset(); }}
            placeholder="Tìm theo tên nghệ sĩ..."
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] pl-10 pr-4 py-2 text-sm text-white outline-none focus:border-[#F5C542]"
          />
        </div>
      </div>

      <div className="rounded-2xl bg-[#202330] border border-[#2E3346] overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="bg-[#272B3B] text-[11px] uppercase text-[#9CA3AF]">
            <tr>
              <th className="px-4 py-3">Nghệ sĩ</th>
              <th className="px-4 py-3">Vai trò</th>
              <th className="px-4 py-3">Quốc tịch</th>
              <th className="px-4 py-3">Phim đã gắn</th>
              <th className="px-4 py-3 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#2E3346]">
            {isLoading ? (
              <tr><td colSpan={5} className="px-4 py-8 text-center text-[#9CA3AF]">Đang tải...</td></tr>
            ) : (
              data?.items.map((p) => (
                <tr key={p.id}>
                  <td className="px-4 py-3">
                    <div className="flex items-center gap-3">
                      <img src={p.portraitUrl || '/seed-media/saigon-noir.jpg'} alt={p.fullName}
                        className="w-10 h-10 rounded-full object-cover border border-[#2E3346]" />
                      <div>
                        <p className="font-bold text-white">{p.fullName}</p>
                        <p className="text-xs text-[#9CA3AF]">{p.originalName}</p>
                      </div>
                    </div>
                  </td>
                  <td className="px-4 py-3">
                    <span className="rounded-full bg-[#38BDF8]/15 text-[#38BDF8] px-2.5 py-0.5 text-[11px] font-bold">
                      {p.roleType}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-xs text-[#D1D5DB]">{p.nationality || '—'}</td>
                  <td className="px-4 py-3 text-xs font-bold text-[#F5C542]">{p.filmCount || 0} phim</td>
                  <td className="px-4 py-3 text-right">
                    <div className="flex justify-end gap-1.5">
                      <button
                        onClick={() => { setCreditTarget(p); setCreditFilmId(''); setCharacterName(''); }}
                        className="p-1.5 rounded-lg bg-[#272B3B] hover:text-[#F5C542] cursor-pointer"
                        title="Gắn phim tham gia"
                      >
                        <Link2 className="w-4 h-4" />
                      </button>
                      <button
                        onClick={async () => {
                          if (!confirm(`Xóa hồ sơ ${p.fullName}? Các liên kết credit phim sẽ bị gỡ.`)) return;
                          await staffService.deletePerson(p.id);
                          toast.info('Đã xóa hồ sơ nghệ sĩ');
                          refetch();
                        }}
                        className="p-1.5 rounded-lg bg-[#272B3B] text-[#EF4444] cursor-pointer"
                      >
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
        hasPrevious={Boolean(data?.hasPrevious)}
        hasNext={Boolean(data?.hasNext)}
        isFetching={isFetching}
        itemCount={data?.items.length ?? 0}
        itemLabel="nghệ sĩ"
        onPrev={() => pagination.goPrev(data?.prevCursor ?? null)}
        onNext={() => pagination.goNext(data?.nextCursor ?? null)}
      />

      {modalOpen && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/75 p-4">
          <form onSubmit={handleSavePerson} className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <div className="flex justify-between items-center">
              <h3 className="text-lg font-bold text-white">Thêm diễn viên / đạo diễn</h3>
              <button type="button" onClick={() => setModalOpen(false)} className="text-[#9CA3AF]"><X className="w-5 h-5" /></button>
            </div>
            <input required placeholder="Họ tên đầy đủ *" value={fullName} onChange={(e) => setFullName(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            <input placeholder="Tên gốc / Nghệ danh" value={originalName} onChange={(e) => setOriginalName(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            <div className="grid grid-cols-2 gap-3">
              <select value={roleType} onChange={(e) => setRoleType(e.target.value as PersonRoleType)}
                className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white">
                <option value="ACTOR">Diễn viên</option>
                <option value="DIRECTOR">Đạo diễn</option>
                <option value="BOTH">Cả hai</option>
              </select>
              <input placeholder="Quốc tịch" value={nationality} onChange={(e) => setNationality(e.target.value)}
                className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            </div>
            <textarea rows={3} placeholder="Tiểu sử ngắn" value={biography} onChange={(e) => setBiography(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            <input type="file" accept="image/*" onChange={(e) => setPortraitFile(e.target.files?.[0] || null)} className="text-xs text-[#9CA3AF]" />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setModalOpen(false)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB]">Hủy</button>
              <button type="submit" className="rounded-xl bg-[#F5C542] text-[#191B24] font-bold px-5 py-2 text-xs cursor-pointer">Lưu</button>
            </div>
          </form>
        </div>
      )}

      {creditTarget && (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/75 p-4">
          <form onSubmit={handleAssignCredit} className="w-full max-w-md rounded-2xl bg-[#202330] border border-[#2E3346] p-6 space-y-4">
            <h3 className="text-lg font-bold text-white">Gắn phim cho {creditTarget.fullName}</h3>
            <select required value={creditFilmId} onChange={(e) => setCreditFilmId(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white">
              <option value="">-- Chọn phim --</option>
              {filmsPage?.items.map((f) => <option key={f.id} value={f.id}>{f.viTitle}</option>)}
            </select>
            <select value={creditRole} onChange={(e) => setCreditRole(e.target.value as 'ACTOR' | 'DIRECTOR')}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white">
              <option value="ACTOR">Diễn viên (ACTOR)</option>
              <option value="DIRECTOR">Đạo diễn (DIRECTOR)</option>
            </select>
            <input placeholder="Tên nhân vật (nếu là diễn viên)" value={characterName} onChange={(e) => setCharacterName(e.target.value)}
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-sm text-white" />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setCreditTarget(null)} className="rounded-xl bg-[#272B3B] px-4 py-2 text-xs text-[#D1D5DB]">Hủy</button>
              <button type="submit" className="rounded-xl bg-[#F5C542] text-[#191B24] font-bold px-5 py-2 text-xs cursor-pointer">Lưu liên kết</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
