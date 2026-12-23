import React, { useState, useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Search,
  ChevronDown,
  User,
  Heart,
  ListVideo,
  History,
  LogOut,
  ShieldCheck,
  Menu,
  X,
  Film,
  Users,
} from 'lucide-react';
import { BrandLogo } from './BrandLogo';
import { catalogService } from '../../services/catalogService';
import { useAuthStore } from '../../store/authStore';
import { useDebounce } from '../../hooks/useDebounce';
import { AUTH_MODE, keycloakAuthService } from '../../services/keycloakAuthService';
import { toast } from '../../store/toastStore';

export const Header: React.FC = () => {
  const [scrolled, setScrolled] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [searchFocused, setSearchFocused] = useState(false);
  const [openMenu, setOpenMenu] = useState<'topic' | 'genre' | 'country' | 'user' | null>(null);
  const [mobileOpen, setMobileOpen] = useState(false);

  const debouncedQuery = useDebounce(searchQuery, 260);
  const navigate = useNavigate();
  const { user, clearSession } = useAuthStore();
  const searchRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 24);
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  useEffect(() => {
    const handleOutside = (e: MouseEvent) => {
      if (searchRef.current && !searchRef.current.contains(e.target as Node)) {
        setSearchFocused(false);
      }
    };
    document.addEventListener('mousedown', handleOutside);
    return () => document.removeEventListener('mousedown', handleOutside);
  }, []);

  const { data: taxonomies } = useQuery({
    queryKey: ['taxonomies'],
    queryFn: () => catalogService.getTaxonomies(),
    staleTime: 300_000,
  });

  const { data: suggestions = [], isFetching: suggestionsLoading } = useQuery({
    queryKey: ['autocomplete', debouncedQuery],
    queryFn: () => catalogService.autocomplete(debouncedQuery, 8),
    enabled: debouncedQuery.trim().length >= 1,
  });

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const q = searchQuery.trim();
    if (!q) {
      toast.warning('Vui lòng nhập từ khóa phim hoặc tên diễn viên');
      return;
    }
    setSearchFocused(false);
    navigate(`/tim-kiem?q=${encodeURIComponent(q)}`);
  };

  const handleLogout = () => {
    clearSession();
    setOpenMenu(null);
    toast.info('Bạn đã đăng xuất khỏi Phim Bụi');
    if (AUTH_MODE === 'keycloak') {
      window.location.href = keycloakAuthService.getKeycloakLogoutUrl();
    } else {
      navigate('/phimhay');
    }
  };

  return (
    <header
      className={`fixed top-0 left-0 right-0 z-50 transition-all duration-300 ${
        scrolled
          ? 'bg-[#191B24]/95 backdrop-blur-md border-b border-[#2E3346]/80 shadow-xl'
          : 'bg-gradient-to-b from-[#191B24]/95 via-[#191B24]/70 to-transparent'
      }`}
    >
      <div className="mx-auto max-w-[1440px] px-4 lg:px-8 h-[68px] flex items-center justify-between gap-4">
        {/* Left: Brand Logo + Search */}
        <div className="flex items-center gap-4 lg:gap-6 flex-1 min-w-0">
          <BrandLogo variant="full" size="md" isHeader />

          {/* Global Search Input with Autocomplete */}
          <div ref={searchRef} className="relative hidden md:block w-full max-w-[320px]">
            <form onSubmit={handleSearchSubmit} className="relative">
              <Search className="w-4 h-4 text-[#9CA3AF] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={searchQuery}
                onFocus={() => setSearchFocused(true)}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Tìm kiếm phim, diễn viên..."
                className="w-full rounded-full bg-[#272B3B]/90 border border-[#2E3346] focus:border-[#F5C542] focus:ring-2 focus:ring-[#F5C542]/25 pl-10 pr-4 py-2 text-sm text-white placeholder-[#9CA3AF] outline-none transition"
              />
            </form>

            {searchFocused && searchQuery.trim().length > 0 && (
              <div className="absolute left-0 right-0 mt-2 rounded-2xl bg-[#202330] border border-[#2E3346] shadow-2xl overflow-hidden z-50">
                {suggestionsLoading || searchQuery.trim() !== debouncedQuery.trim() ? (
                  <div className="p-4 text-center text-xs text-[#9CA3AF]">
                    Đang tìm kiếm "{searchQuery.trim()}"...
                  </div>
                ) : suggestions.length === 0 ? (
                  <div className="p-4 text-center text-xs text-[#9CA3AF]">
                    Không tìm thấy gợi ý cho "{searchQuery}"
                  </div>
                ) : (
                  <div className="divide-y divide-[#2E3346]/60 max-h-96 overflow-y-auto">
                    {suggestions.map((item) => (
                      <button
                        key={`${item.type}-${item.id}`}
                        type="button"
                        onClick={() => {
                          setSearchFocused(false);
                          setSearchQuery('');
                          navigate(item.type === 'FILM' ? `/phim/${item.slug}` : `/nghe-si/${item.id}`);
                        }}
                        className="w-full flex items-center gap-3 p-2.5 hover:bg-[#272B3B] text-left transition cursor-pointer"
                      >
                        <img
                          src={item.imageUrl || '/seed-media/saigon-noir.jpg'}
                          alt={item.title}
                          className={`w-10 h-12 object-cover shrink-0 bg-[#191B24] ${
                            item.type === 'PERSON' ? 'rounded-full h-10' : 'rounded-lg'
                          }`}
                        />
                        <div className="min-w-0 flex-1">
                          <div className="flex items-center gap-1.5">
                            {item.type === 'FILM' ? (
                              <Film className="w-3 h-3 text-[#F5C542] shrink-0" />
                            ) : (
                              <Users className="w-3 h-3 text-[#38BDF8] shrink-0" />
                            )}
                            <p className="text-sm font-semibold text-white truncate">{item.title}</p>
                          </div>
                          <p className="text-xs text-[#9CA3AF] truncate">
                            {item.subtitle} {item.releaseYear ? `• ${item.releaseYear}` : ''}
                          </p>
                        </div>
                        {item.qualityBadge && (
                          <span className="rounded bg-[#F5C542]/15 text-[#F5C542] px-1.5 py-0.5 text-[10px] font-bold">
                            {item.qualityBadge}
                          </span>
                        )}
                      </button>
                    ))}
                    <button
                      type="button"
                      onClick={handleSearchSubmit}
                      className="w-full py-2.5 text-xs font-semibold text-[#F5C542] hover:bg-[#272B3B] transition cursor-pointer"
                    >
                      Xem tất cả kết quả cho "{searchQuery}" →
                    </button>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>

        {/* Center: Main Navigation Menu (Chủ đề, Thể loại, Phim lẻ, Phim bộ, Quốc gia) */}
        <nav className="hidden lg:flex items-center gap-0.5 text-sm font-medium text-[#D1D5DB] shrink-0">
          <Link to="/phimhay" className="px-3 py-2 rounded-lg hover:text-[#F5C542] transition">
            Trang chủ
          </Link>

          {/* Chủ đề Dropdown */}
          <div
            className="relative"
            onMouseEnter={() => setOpenMenu('topic')}
            onMouseLeave={() => setOpenMenu(null)}
          >
            <button className="flex items-center gap-1 px-3 py-2 rounded-lg hover:text-[#F5C542] transition cursor-pointer">
              Chủ đề <ChevronDown className="w-3.5 h-3.5" />
            </button>
            {openMenu === 'topic' && taxonomies?.topics && (
              <div className="absolute left-0 top-full pt-1 w-64">
                <div className="rounded-xl bg-[#202330] border border-[#2E3346] p-2 shadow-2xl grid gap-1">
                  {taxonomies.topics.map((t) => (
                    <Link
                      key={t.id}
                      to={`/chu-de/${t.slug}`}
                      onClick={() => setOpenMenu(null)}
                      className="px-3 py-2 rounded-lg text-sm text-[#D1D5DB] hover:bg-[#272B3B] hover:text-[#F5C542] transition"
                    >
                      {t.name}
                    </Link>
                  ))}
                </div>
              </div>
            )}
          </div>

          {/* Thể loại Dropdown */}
          <div
            className="relative"
            onMouseEnter={() => setOpenMenu('genre')}
            onMouseLeave={() => setOpenMenu(null)}
          >
            <button className="flex items-center gap-1 px-3 py-2 rounded-lg hover:text-[#F5C542] transition cursor-pointer">
              Thể loại <ChevronDown className="w-3.5 h-3.5" />
            </button>
            {openMenu === 'genre' && taxonomies?.genres && (
              <div className="absolute left-0 top-full pt-1 w-[420px]">
                <div className="rounded-xl bg-[#202330] border border-[#2E3346] p-3 shadow-2xl grid grid-cols-2 gap-1">
                  {taxonomies.genres.map((g) => (
                    <Link
                      key={g.id}
                      to={`/the-loai/${g.slug}`}
                      onClick={() => setOpenMenu(null)}
                      className="px-3 py-2 rounded-lg text-sm text-[#D1D5DB] hover:bg-[#272B3B] hover:text-[#F5C542] transition"
                    >
                      {g.name}
                    </Link>
                  ))}
                </div>
              </div>
            )}
          </div>

          <Link to="/phim-le" className="px-3 py-2 rounded-lg hover:text-[#F5C542] transition">
            Phim lẻ
          </Link>
          <Link to="/phim-bo" className="px-3 py-2 rounded-lg hover:text-[#F5C542] transition">
            Phim bộ
          </Link>

          {/* Quốc gia Dropdown */}
          <div
            className="relative"
            onMouseEnter={() => setOpenMenu('country')}
            onMouseLeave={() => setOpenMenu(null)}
          >
            <button className="flex items-center gap-1 px-3 py-2 rounded-lg hover:text-[#F5C542] transition cursor-pointer">
              Quốc gia <ChevronDown className="w-3.5 h-3.5" />
            </button>
            {openMenu === 'country' && taxonomies?.countries && (
              <div className="absolute right-0 top-full pt-1 w-60">
                <div className="rounded-xl bg-[#202330] border border-[#2E3346] p-2 shadow-2xl grid grid-cols-2 gap-1">
                  {taxonomies.countries.map((c) => (
                    <Link
                      key={c.id}
                      to={`/quoc-gia/${c.slug}`}
                      onClick={() => setOpenMenu(null)}
                      className="px-3 py-2 rounded-lg text-sm text-[#D1D5DB] hover:bg-[#272B3B] hover:text-[#F5C542] transition"
                    >
                      {c.name}
                    </Link>
                  ))}
                </div>
              </div>
            )}
          </div>
        </nav>

        {/* Right: Thành viên / User Menu */}
        <div className="flex items-center gap-2.5 shrink-0">
          {!user ? (
            <button
              onClick={() => {
                if (AUTH_MODE === 'keycloak') {
                  keycloakAuthService.startKeycloakLogin(window.location.pathname);
                } else {
                  navigate('/dang-nhap');
                }
              }}
              className="flex items-center gap-2 rounded-full bg-[#F5C542] hover:bg-[#E5B32E] text-[#191B24] font-semibold text-sm px-4 py-2 shadow-lg transition cursor-pointer"
            >
              <User className="w-4 h-4" />
              <span>Thành viên</span>
            </button>
          ) : (
            <div className="relative">
              <button
                onClick={() => setOpenMenu(openMenu === 'user' ? null : 'user')}
                className="flex items-center gap-2.5 rounded-full bg-[#202330] hover:bg-[#272B3B] border border-[#2E3346] pl-1.5 pr-3 py-1 transition cursor-pointer"
              >
                {user.avatarUrl ? (
                  <img
                    src={user.avatarUrl}
                    alt={user.fullName}
                    className="w-8 h-8 rounded-full object-cover border border-[#F5C542]"
                  />
                ) : (
                  <div className="w-8 h-8 rounded-full bg-[#F5C542] text-[#191B24] font-bold text-xs flex items-center justify-center">
                    {user.firstName?.[0]?.toUpperCase() || 'U'}
                  </div>
                )}
                <span className="hidden sm:block text-sm font-medium text-white max-w-[120px] truncate">
                  {user.fullName}
                </span>
                <ChevronDown className="w-3.5 h-3.5 text-[#9CA3AF]" />
              </button>

              {openMenu === 'user' && (
                <div className="absolute right-0 mt-2 w-60 rounded-2xl bg-[#202330] border border-[#2E3346] shadow-2xl overflow-hidden py-1.5 z-50">
                  <div className="px-4 py-2.5 border-b border-[#2E3346]">
                    <p className="text-sm font-semibold text-white truncate">{user.fullName}</p>
                    <p className="text-xs text-[#9CA3AF] truncate">{user.email}</p>
                    <span className="inline-block mt-1 rounded-full bg-[#38BDF8]/15 text-[#38BDF8] px-2 py-0.5 text-[10px] font-bold">
                      {user.role === 'STAFF' ? 'QUẢN TRỊ VIÊN (STAFF)' : 'THÀNH VIÊN'}
                    </span>
                  </div>

                  {user.role === 'STAFF' ? (
                    <>
                      <Link
                        to="/staff/dashboard"
                        onClick={() => setOpenMenu(null)}
                        className="flex items-center gap-2.5 px-4 py-2.5 text-sm text-[#F5C542] hover:bg-[#272B3B] font-medium"
                      >
                        <ShieldCheck className="w-4 h-4" /> Bảng điều khiển Staff
                      </Link>
                      <Link
                        to="/staff/profile"
                        onClick={() => setOpenMenu(null)}
                        className="flex items-center gap-2.5 px-4 py-2.5 text-sm text-[#D1D5DB] hover:bg-[#272B3B]"
                      >
                        <User className="w-4 h-4" /> Hồ sơ Staff
                      </Link>
                    </>
                  ) : (
                    <>
                      <Link
                        to="/tai-khoan"
                        onClick={() => setOpenMenu(null)}
                        className="flex items-center gap-2.5 px-4 py-2.5 text-sm text-[#D1D5DB] hover:bg-[#272B3B] hover:text-[#F5C542]"
                      >
                        <User className="w-4 h-4" /> Tài khoản
                      </Link>
                      <Link
                        to="/tai-khoan/yeu-thich"
                        onClick={() => setOpenMenu(null)}
                        className="flex items-center gap-2.5 px-4 py-2.5 text-sm text-[#D1D5DB] hover:bg-[#272B3B] hover:text-[#F5C542]"
                      >
                        <Heart className="w-4 h-4" /> Phim yêu thích
                      </Link>
                      <Link
                        to="/tai-khoan/danh-sach"
                        onClick={() => setOpenMenu(null)}
                        className="flex items-center gap-2.5 px-4 py-2.5 text-sm text-[#D1D5DB] hover:bg-[#272B3B] hover:text-[#F5C542]"
                      >
                        <ListVideo className="w-4 h-4" /> Danh sách phát
                      </Link>
                      <Link
                        to="/tai-khoan/xem-tiep"
                        onClick={() => setOpenMenu(null)}
                        className="flex items-center gap-2.5 px-4 py-2.5 text-sm text-[#D1D5DB] hover:bg-[#272B3B] hover:text-[#F5C542]"
                      >
                        <History className="w-4 h-4" /> Xem tiếp
                      </Link>
                    </>
                  )}

                  <div className="border-t border-[#2E3346] mt-1 pt-1">
                    <button
                      onClick={handleLogout}
                      className="w-full flex items-center gap-2.5 px-4 py-2.5 text-sm text-[#EF4444] hover:bg-[#272B3B] cursor-pointer"
                    >
                      <LogOut className="w-4 h-4" /> Đăng xuất
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* Mobile Drawer Trigger */}
          <button
            onClick={() => setMobileOpen(!mobileOpen)}
            className="lg:hidden rounded-lg p-2 bg-[#202330] border border-[#2E3346] text-white"
            aria-label="Mở menu"
          >
            {mobileOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>
        </div>
      </div>

      {/* Mobile Menu Drawer */}
      {mobileOpen && (
        <div className="lg:hidden bg-[#202330] border-b border-[#2E3346] px-4 py-4 space-y-3">
          <form onSubmit={handleSearchSubmit} className="relative">
            <Search className="w-4 h-4 text-[#9CA3AF] absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Tìm kiếm phim, diễn viên..."
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] pl-10 pr-4 py-2.5 text-sm text-white"
            />
          </form>
          <div className="grid grid-cols-2 gap-2 text-sm">
            <Link to="/phimhay" onClick={() => setMobileOpen(false)} className="rounded-lg bg-[#272B3B] px-3 py-2 text-white">
              Trang chủ
            </Link>
            <Link to="/phim-le" onClick={() => setMobileOpen(false)} className="rounded-lg bg-[#272B3B] px-3 py-2 text-white">
              Phim lẻ
            </Link>
            <Link to="/phim-bo" onClick={() => setMobileOpen(false)} className="rounded-lg bg-[#272B3B] px-3 py-2 text-white">
              Phim bộ
            </Link>
            <Link to="/danh-muc" onClick={() => setMobileOpen(false)} className="rounded-lg bg-[#272B3B] px-3 py-2 text-white">
              Bộ lọc nâng cao
            </Link>
          </div>
        </div>
      )}
    </header>
  );
};
