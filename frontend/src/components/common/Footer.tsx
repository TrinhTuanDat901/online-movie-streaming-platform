import React from 'react';
import { Link } from 'react-router-dom';
import { BrandLogo } from './BrandLogo';

export const Footer: React.FC = () => {
  const scrollToTop = () => {
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <footer className="mt-16 border-t border-[#2E3346] bg-[#14161E]">
      <div className="mx-auto max-w-[1440px] px-4 lg:px-8 py-12">
        <div className="flex flex-col md:flex-row items-start gap-10 lg:gap-20">
          <div className="shrink-0 min-w-[200px]">
            <h4 className="text-sm font-bold text-white uppercase tracking-wider mb-3">Khám phá</h4>
            <ul className="space-y-2 text-sm text-[#9CA3AF]">
              <li>
                <Link to="/phimhay" onClick={scrollToTop} className="hover:text-[#F5C542] transition">
                  Phim Hay Trang Chủ
                </Link>
              </li>
              <li>
                <Link to="/phim-le" onClick={scrollToTop} className="hover:text-[#F5C542] transition">
                  Phim Lẻ Tuyển Chọn
                </Link>
              </li>
              <li>
                <Link to="/phim-bo" onClick={scrollToTop} className="hover:text-[#F5C542] transition">
                  Phim Bộ Mới Nhất
                </Link>
              </li>
              <li>
                <Link to="/danh-muc" onClick={scrollToTop} className="hover:text-[#F5C542] transition">
                  Bộ Lọc Phim Nâng Cao
                </Link>
              </li>
            </ul>
          </div>

          <div className="space-y-4 max-w-xl">
            <div onClick={scrollToTop} className="inline-block">
              <BrandLogo variant="full" size="lg" />
            </div>
            <p className="text-sm text-[#9CA3AF] leading-relaxed">
              Phim Bụi — Nền tảng xem phim trực tuyến chất lượng cao 4K không quảng cáo. Kho phim lẻ, phim bộ,
              phim chiếu rạp, anime tuyển chọn hỗ trợ Vietsub, Thuyết minh và Lồng tiếng mượt mà trên mọi thiết bị.
            </p>
          </div>
        </div>

        <div className="mt-10 pt-6 border-t border-[#2E3346]/60 flex items-center justify-between text-xs text-[#9CA3AF]">
          <p>© 2026 Phim Bụi — Phim nét không bụi. Bảo lưu mọi quyền.</p>
        </div>
      </div>
    </footer>
  );
};
