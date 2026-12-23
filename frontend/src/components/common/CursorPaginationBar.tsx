import React from 'react';
import { ArrowLeft, ArrowRight } from 'lucide-react';

interface CursorPaginationBarProps {
  pageNumber: number;
  hasPrevious: boolean;
  hasNext: boolean;
  isFetching?: boolean;
  itemCount?: number;
  itemLabel?: string;
  onPrev: () => void;
  onNext: () => void;
}

export const CursorPaginationBar: React.FC<CursorPaginationBarProps> = ({
  pageNumber,
  hasPrevious,
  hasNext,
  isFetching = false,
  itemCount,
  itemLabel = 'mục',
  onPrev,
  onNext,
}) => {
  if (!hasPrevious && !hasNext && pageNumber <= 1) {
    return null;
  }

  return (
    <div className="flex flex-wrap items-center justify-center gap-3 pt-4">
      <button
        type="button"
        disabled={!hasPrevious || isFetching}
        onClick={onPrev}
        aria-label="Trang trước"
        className="inline-flex items-center gap-2 rounded-full bg-[#202330] border border-[#2E3346] hover:border-[#F5C542] hover:text-[#F5C542] disabled:opacity-35 disabled:hover:border-[#2E3346] disabled:hover:text-[#9CA3AF] disabled:cursor-not-allowed px-4 py-2.5 text-xs font-semibold text-white transition cursor-pointer"
      >
        <ArrowLeft className="w-4 h-4" />
        <span>Trang trước</span>
      </button>

      <div className="inline-flex items-center gap-2 rounded-full bg-[#202330] border border-[#2E3346] px-5 py-2.5 text-xs font-semibold text-[#D1D5DB]">
        <span>Trang</span>
        <span className="inline-flex items-center justify-center min-w-[26px] rounded-md bg-[#191B24] border border-[#2E3346] px-2 py-0.5 font-extrabold text-[#F5C542]">
          {pageNumber}
        </span>
        {typeof itemCount === 'number' && (
          <span className="text-[#9CA3AF] hidden sm:inline">
            • {itemCount} {itemLabel}
          </span>
        )}
      </div>

      <button
        type="button"
        disabled={!hasNext || isFetching}
        onClick={onNext}
        aria-label="Trang sau"
        className="inline-flex items-center gap-2 rounded-full bg-[#202330] border border-[#2E3346] hover:border-[#F5C542] hover:text-[#F5C542] disabled:opacity-35 disabled:hover:border-[#2E3346] disabled:hover:text-[#9CA3AF] disabled:cursor-not-allowed px-4 py-2.5 text-xs font-semibold text-white transition cursor-pointer"
      >
        <span>Trang sau</span>
        <ArrowRight className="w-4 h-4" />
      </button>
    </div>
  );
};
