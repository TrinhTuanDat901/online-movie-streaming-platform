import { useCallback, useState } from 'react';
import { CursorDirection } from '../types';

export interface CursorPaginationState {
  cursor: string | null;
  direction: CursorDirection;
  pageNumber: number;
  goNext: (nextCursor: string | null) => void;
  goPrev: (prevCursor: string | null) => void;
  reset: () => void;
}

export function useCursorPagination(scrollToTop = false): CursorPaginationState {
  const [cursor, setCursor] = useState<string | null>(null);
  const [direction, setDirection] = useState<CursorDirection>('NEXT');
  const [pageNumber, setPageNumber] = useState<number>(1);

  const goNext = useCallback(
    (nextCursor: string | null) => {
      if (!nextCursor) return;
      setCursor(nextCursor);
      setDirection('NEXT');
      setPageNumber((p) => p + 1);
      if (scrollToTop && typeof window !== 'undefined') {
        window.scrollTo({ top: 0, behavior: 'smooth' });
      }
    },
    [scrollToTop]
  );

  const goPrev = useCallback(
    (prevCursor: string | null) => {
      if (!prevCursor) return;
      setCursor(prevCursor);
      setDirection('PREV');
      setPageNumber((p) => Math.max(1, p - 1));
      if (scrollToTop && typeof window !== 'undefined') {
        window.scrollTo({ top: 0, behavior: 'smooth' });
      }
    },
    [scrollToTop]
  );

  const reset = useCallback(() => {
    setCursor(null);
    setDirection('NEXT');
    setPageNumber(1);
  }, []);

  return { cursor, direction, pageNumber, goNext, goPrev, reset };
}
