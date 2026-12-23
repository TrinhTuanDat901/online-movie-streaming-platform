import { AudioVersion, IssueCategory, IssueStatus, Visibility, CommentStatus } from '../types';

export const AGE_RATING_OPTIONS = [
  { value: 'Mọi độ tuổi', label: 'Mọi độ tuổi' },
  { value: '13+', label: '13+' },
  { value: '16+', label: '16+' },
  { value: '18+', label: '18+' },
] as const;

export function formatAgeRating(raw?: string): string {
  if (!raw) return '';
  switch (raw.trim().toUpperCase()) {
    case 'P':
    case 'MỌI ĐỘ TUỔI':
      return 'Mọi độ tuổi';
    case 'T13':
    case '13+':
      return '13+';
    case 'T16':
    case '16+':
      return '16+';
    case 'T18':
    case '18+':
      return '18+';
    default:
      return raw.trim();
  }
}

export function formatAudioVersion(v?: string): string {
  switch (v as AudioVersion) {
    case 'VIETSUB': return 'Vietsub';
    case 'THUYET_MINH': return 'Thuyết minh';
    case 'LONG_TIENG': return 'Lồng tiếng';
    default: return v || '';
  }
}

export function formatIssueCategory(cat: IssueCategory): string {
  switch (cat) {
    case 'VIDEO_NOT_LOADING': return 'Video không tải được';
    case 'SUBTITLE_ISSUE': return 'Lỗi phụ đề / lệch tiếng';
    case 'WRONG_EPISODE': return 'Sai tập phim';
    case 'AUDIO_ISSUE': return 'Lỗi âm thanh';
    case 'OTHER': return 'Lỗi khác';
  }
}

export function formatIssueStatus(status: IssueStatus): string {
  switch (status) {
    case 'OPEN': return 'Chờ xử lý';
    case 'IN_PROGRESS': return 'Đang xử lý';
    case 'RESOLVED': return 'Đã giải quyết';
    case 'REJECTED': return 'Từ chối';
  }
}

export function formatVisibility(v: Visibility): string {
  switch (v) {
    case 'PUBLISHED': return 'Đã xuất bản';
    case 'DRAFT': return 'Bản nháp';
    case 'HIDDEN': return 'Đang ẩn';
  }
}

export function formatCommentStatus(s: CommentStatus): string {
  switch (s) {
    case 'PUBLISHED': return 'Hiển thị';
    case 'FLAGGED': return 'Bị báo cáo';
    case 'HIDDEN': return 'Đã ẩn';
    case 'DELETED': return 'Đã xóa';
  }
}

export function formatTimestamp(seconds?: number): string {
  if (!seconds || seconds < 0 || Number.isNaN(seconds)) return '00:00';
  const total = Math.floor(seconds);
  const h = Math.floor(total / 3600);
  const m = Math.floor((total % 3600) / 60);
  const s = total % 60;
  const pad = (n: number) => n.toString().padStart(2, '0');
  return h > 0 ? `${pad(h)}:${pad(m)}:${pad(s)}` : `${pad(m)}:${pad(s)}`;
}

export function formatDateTime(iso?: string): string {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatCompactViews(views?: number): string {
  if (!views) return '0';
  if (views >= 1_000_000) return `${(views / 1_000_000).toFixed(1)}M`;
  if (views >= 1_000) return `${(views / 1_000).toFixed(1)}K`;
  return String(views);
}

export function toSlug(input: string): string {
  return input
    .toLowerCase()
    .replace(/đ/g, 'd')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 150);
}

export function getErrorMessage(err: unknown, fallback = 'Đã xảy ra lỗi, vui lòng thử lại'): string {
  if (typeof err === 'object' && err !== null) {
    const anyErr = err as { response?: { data?: { message?: string } }; message?: string };
    if (anyErr.response?.data?.message) return anyErr.response.data.message;
    if (anyErr.message) return anyErr.message;
  }
  return fallback;
}
