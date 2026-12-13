import { useLayoutEffect, useRef } from 'react';
import { PageMetadata } from '../../types/api';
import './pagination.css';

type PageToken = number | 'ellipsis';

function buildPageTokens(currentPage: number, totalPages: number): PageToken[] {
  if (totalPages <= 7) {
    return Array.from({ length: totalPages }, (_, index) => index);
  }
  const start = Math.max(1, Math.min(currentPage - 1, totalPages - 4));
  const end = Math.min(totalPages - 2, Math.max(currentPage + 1, 3));
  const tokens: PageToken[] = [0];
  if (start > 2) {
    tokens.push('ellipsis');
  } else if (start === 2) {
    tokens.push(1);
  }
  for (let i = start; i <= end; i++) {
    tokens.push(i);
  }
  if (end < totalPages - 3) {
    tokens.push('ellipsis');
  } else if (end === totalPages - 3) {
    tokens.push(totalPages - 2);
  }
  tokens.push(totalPages - 1);
  return tokens;
}

export function Pagination({
  page,
  onChange,
  unit,
  disabled = false,
  ariaLabel = 'Phân trang',
}: {
  page: PageMetadata;
  onChange: (nextPage: number) => void;
  unit: string;
  disabled?: boolean;
  ariaLabel?: string;
}) {
  const prevRef = useRef<HTMLButtonElement>(null);
  const nextRef = useRef<HTMLButtonElement>(null);
  const lastClickedRef = useRef<'prev' | 'next' | null>(null);

  const hasPrev = page.number > 0;
  const hasNext = page.number + 1 < page.totalPages;
  const start = page.number * page.size + 1;
  const end = Math.min((page.number + 1) * page.size, page.totalElements);

  useLayoutEffect(() => {
    if (disabled || page.totalPages <= 1) return;
    if (lastClickedRef.current === 'next' && !hasNext) {
      if (document.activeElement === nextRef.current || document.activeElement === document.body) {
        prevRef.current?.focus();
      }
      lastClickedRef.current = null;
    } else if (lastClickedRef.current === 'prev' && !hasPrev) {
      if (document.activeElement === prevRef.current || document.activeElement === document.body) {
        nextRef.current?.focus();
      }
      lastClickedRef.current = null;
    } else if (!hasNext && document.activeElement === nextRef.current) {
      prevRef.current?.focus();
    } else if (!hasPrev && document.activeElement === prevRef.current) {
      nextRef.current?.focus();
    }
  }, [disabled, hasPrev, hasNext, page.number, page.totalPages]);

  const tokens = page.totalPages > 1 ? buildPageTokens(page.number, page.totalPages) : [];

  return (
    <footer className="cl-pagination">
      <span className="cl-pagination-summary">
        {page.totalElements
          ? `Hiển thị ${start}–${end} trên ${page.totalElements} ${unit}`
          : `Chưa có ${unit}`}
      </span>
      {page.totalPages > 1 && (
        <nav className="cl-pagination-nav" aria-label={ariaLabel}>
          <button
            ref={prevRef}
            type="button"
            className="cl-pagination-btn"
            disabled={disabled || !hasPrev}
            onClick={() => {
              lastClickedRef.current = 'prev';
              onChange(page.number - 1);
            }}
          >
            Trang trước
          </button>
          {tokens.map((token, idx) =>
            token === 'ellipsis' ? (
              <span key={`e-${idx}`} className="cl-pagination-ellipsis" aria-hidden="true">
                …
              </span>
            ) : (
              <button
                key={token}
                type="button"
                className="cl-pagination-btn cl-pagination-num"
                disabled={disabled}
                aria-label={`Trang ${token + 1}`}
                aria-current={token === page.number ? 'page' : undefined}
                onClick={() => {
                  lastClickedRef.current = null;
                  if (token !== page.number) onChange(token);
                }}
              >
                {token + 1}
              </button>
            ),
          )}
          <button
            ref={nextRef}
            type="button"
            className="cl-pagination-btn"
            disabled={disabled || !hasNext}
            onClick={() => {
              lastClickedRef.current = 'next';
              onChange(page.number + 1);
            }}
          >
            Trang sau
          </button>
        </nav>
      )}
    </footer>
  );
}
