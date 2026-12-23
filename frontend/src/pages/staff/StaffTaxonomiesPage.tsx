import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Plus, Trash2, Image as ImageIcon, Tags } from 'lucide-react';
import { staffService } from '../../services/staffService';
import { getErrorMessage, toSlug } from '../../utils/format';
import { toast } from '../../store/toastStore';

type Tab = 'genres' | 'countries' | 'topics' | 'banners';

export const StaffTaxonomiesPage: React.FC = () => {
  const [tab, setTab] = useState<Tab>('genres');
  const [name, setName] = useState('');
  const [slug, setSlug] = useState('');
  const [desc, setDesc] = useState('');
  const [order, setOrder] = useState(0);

  // Banner form
  const [bannerFilmId, setBannerFilmId] = useState('');
  const [bannerTagline, setBannerTagline] = useState('');
  const [bannerOrder, setBannerOrder] = useState(1);
  const [bannerFile, setBannerFile] = useState<File | null>(null);

  const { data: items = [], refetch } = useQuery({
    queryKey: ['staff-taxonomies', tab],
    queryFn: () => staffService.listTaxonomies(tab as 'genres' | 'countries' | 'topics'),
    enabled: tab !== 'banners',
  });

  const { data: banners = [], refetch: refetchBanners } = useQuery({
    queryKey: ['staff-banners'],
    queryFn: () => staffService.listBanners(),
    enabled: tab === 'banners',
  });

  const { data: filmsPage } = useQuery({
    queryKey: ['staff-films-select'],
    queryFn: () => staffService.listFilms({ visibility: 'PUBLISHED', size: 50 }),
    enabled: tab === 'banners',
  });

  const handleAddTaxonomy = async (e: React.FormEvent) => {
    e.preventDefault();
    if (tab === 'banners') return;
    try {
      await staffService.saveTaxonomy(tab, null, {
        name: name.trim(),
        slug: slug.trim(),
        description: desc.trim() || null,
        displayOrder: Number(order),
        isHidden: false,
      });
      setName(''); setSlug(''); setDesc('');
      toast.success('Đã thêm danh mục mới và xóa cache điều hướng!');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleToggleHidden = async (item: { id: string; name: string; slug: string; description?: string; displayOrder: number; isHidden: boolean }) => {
    if (tab === 'banners') return;
    try {
      await staffService.saveTaxonomy(tab, item.id, {
        name: item.name,
        slug: item.slug,
        description: item.description,
        displayOrder: item.displayOrder,
        isHidden: !item.isHidden,
      });
      toast.success('Đã cập nhật trạng thái hiển thị');
      refetch();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleDeleteTaxonomy = async (id: string) => {
    if (tab === 'banners') return;
    try {
      await staffService.deleteTaxonomy(tab, id);
      toast.info('Đã xóa danh mục');
      refetch();
    } catch (err) {
      toast.warning(getErrorMessage(err));
    }
  };

  const handleCreateBanner = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!bannerFilmId) return toast.warning('Chọn phim đã xuất bản để gắn banner');
    try {
      await staffService.saveBanner(
        null,
        { filmId: bannerFilmId, tagline: bannerTagline.trim(), displayOrder: Number(bannerOrder), isActive: true },
        bannerFile
      );
      setBannerTagline('');
      setBannerFile(null);
      toast.success('Đã thêm Banner trang chủ và làm mới cache /phimhay!');
      refetchBanners();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-white">Quản lý Danh mục & Banner Trang chủ</h1>
        <p className="text-xs text-[#9CA3AF] mt-1">Thể loại, Quốc gia, Chủ đề tuyển chọn và Hero Banner (/phimhay) với bảo vệ xóa BR-CM-05.</p>
      </div>

      {/* Tabs */}
      <div className="flex flex-wrap gap-2 border-b border-[#2E3346] pb-3">
        {[
          { key: 'genres', label: 'Thể loại (Genres)' },
          { key: 'countries', label: 'Quốc gia (Countries)' },
          { key: 'topics', label: 'Chủ đề (Topics)' },
          { key: 'banners', label: 'Banner Trang chủ' },
        ].map((t) => (
          <button
            key={t.key}
            onClick={() => setTab(t.key as Tab)}
            className={`rounded-xl px-4 py-2 text-xs font-bold transition cursor-pointer ${
              tab === t.key
                ? 'bg-[#F5C542] text-[#191B24]'
                : 'bg-[#202330] border border-[#2E3346] text-[#D1D5DB] hover:border-[#F5C542]'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab !== 'banners' ? (
        <div className="space-y-5">
          <form onSubmit={handleAddTaxonomy} className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 grid grid-cols-1 sm:grid-cols-5 gap-3">
            <input required placeholder="Tên danh mục" value={name}
              onChange={(e) => { setName(e.target.value); setSlug(toSlug(e.target.value)); }}
              className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-xs text-white" />
            <input required pattern="^[a-z0-9-]+$" placeholder="Slug" value={slug} onChange={(e) => setSlug(e.target.value)}
              className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-xs text-white" />
            <input placeholder="Mô tả ngắn" value={desc} onChange={(e) => setDesc(e.target.value)}
              className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-xs text-white" />
            <input type="number" placeholder="Thứ tự" value={order} onChange={(e) => setOrder(Number(e.target.value))}
              className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-xs text-white" />
            <button type="submit" className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#F5C542] text-[#191B24] font-bold text-xs py-2 cursor-pointer">
              <Plus className="w-4 h-4" /> Thêm mới
            </button>
          </form>

          <div className="rounded-2xl bg-[#202330] border border-[#2E3346] overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-[#272B3B] text-[11px] uppercase text-[#9CA3AF]">
                <tr>
                  <th className="px-4 py-3">Tên</th>
                  <th className="px-4 py-3">Slug</th>
                  <th className="px-4 py-3">Phim đang gắn</th>
                  <th className="px-4 py-3">Trạng thái</th>
                  <th className="px-4 py-3 text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#2E3346]">
                {items.map((item) => (
                  <tr key={item.id}>
                    <td className="px-4 py-3 font-semibold text-white flex items-center gap-2">
                      <Tags className="w-3.5 h-3.5 text-[#F5C542]" /> {item.name}
                    </td>
                    <td className="px-4 py-3 text-xs text-[#9CA3AF]">/{item.slug}</td>
                    <td className="px-4 py-3 text-xs font-bold text-[#38BDF8]">{item.filmCount || 0} phim</td>
                    <td className="px-4 py-3">
                      <button
                        onClick={() => handleToggleHidden(item)}
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold cursor-pointer ${
                          item.isHidden ? 'bg-[#9CA3AF]/15 text-[#9CA3AF]' : 'bg-[#22C55E]/15 text-[#22C55E]'
                        }`}
                      >
                        {item.isHidden ? 'Đang ẩn' : 'Hiển thị'}
                      </button>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        onClick={() => handleDeleteTaxonomy(item.id)}
                        className="p-1.5 rounded-lg bg-[#272B3B] text-[#EF4444] cursor-pointer"
                        title="Xóa danh mục (bị chặn nếu đang có phim)"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : (
        <div className="space-y-5">
          <form onSubmit={handleCreateBanner} className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 grid grid-cols-1 sm:grid-cols-4 gap-3 items-center">
            <select required value={bannerFilmId} onChange={(e) => setBannerFilmId(e.target.value)}
              className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-xs text-white">
              <option value="">-- Chọn phim đã xuất bản --</option>
              {filmsPage?.items.map((f) => (
                <option key={f.id} value={f.id}>{f.viTitle}</option>
              ))}
            </select>
            <input placeholder="Khẩu hiệu quảng bá (Tagline)" value={bannerTagline} onChange={(e) => setBannerTagline(e.target.value)}
              className="rounded-xl bg-[#191B24] border border-[#2E3346] px-3 py-2 text-xs text-white" />
            <input type="file" accept="image/*" onChange={(e) => setBannerFile(e.target.files?.[0] || null)} className="text-xs text-[#9CA3AF]" />
            <button type="submit" className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#F5C542] text-[#191B24] font-bold text-xs py-2 cursor-pointer">
              <ImageIcon className="w-4 h-4" /> Thêm Banner
            </button>
          </form>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {banners.map((b) => (
              <div key={b.id} className="rounded-2xl bg-[#202330] border border-[#2E3346] overflow-hidden">
                <div className="relative aspect-[16/7] bg-[#14161E]">
                  <img src={b.bannerImageUrl} alt={b.filmViTitle} className="h-full w-full object-cover" />
                  <span className="absolute top-2 left-2 rounded-md bg-[#F5C542] text-[#191B24] px-2 py-0.5 text-xs font-extrabold">
                    Thứ tự #{b.displayOrder}
                  </span>
                </div>
                <div className="p-4 flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <p className="text-sm font-bold text-white truncate">{b.filmViTitle}</p>
                    <p className="text-xs text-[#9CA3AF] truncate">{b.tagline || 'Không có tagline'}</p>
                  </div>
                  <button
                    onClick={async () => {
                      await staffService.deleteBanner(b.id);
                      toast.info('Đã xóa banner trang chủ');
                      refetchBanners();
                    }}
                    className="p-2 rounded-lg bg-[#272B3B] text-[#EF4444] cursor-pointer"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
