import React, { useState } from 'react';
import { AlertTriangle, X } from 'lucide-react';
import { IssueCategory } from '../../types';
import { catalogService } from '../../services/catalogService';
import { formatAudioVersion, formatIssueCategory, getErrorMessage } from '../../utils/format';
import { toast } from '../../store/toastStore';

interface ReportIssueModalProps {
  open: boolean;
  onClose: () => void;
  filmId: string;
  filmTitle: string;
  episodeId?: string;
  episodeLabel?: string;
  streamingSourceId?: string;
  serverLabel?: string;
  audioVersion?: string;
}

const CATEGORIES: IssueCategory[] = [
  'VIDEO_NOT_LOADING',
  'SUBTITLE_ISSUE',
  'WRONG_EPISODE',
  'AUDIO_ISSUE',
  'OTHER',
];

export const ReportIssueModal: React.FC<ReportIssueModalProps> = ({
  open,
  onClose,
  filmId,
  filmTitle,
  episodeId,
  episodeLabel,
  streamingSourceId,
  serverLabel,
  audioVersion,
}) => {
  const [category, setCategory] = useState<IssueCategory>('VIDEO_NOT_LOADING');
  const [note, setNote] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (!open) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await catalogService.submitIssueReport({
        filmId,
        episodeId,
        streamingSourceId,
        issueCategory: category,
        note: note.trim() || undefined,
      });
      toast.success('Đã gửi báo lỗi phát phim thành công! Đội ngũ kỹ thuật sẽ xử lý sớm nhất.');
      setNote('');
      onClose();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-[90] flex items-center justify-center bg-[#0F1117]/80 backdrop-blur-sm p-4">
      <div className="w-full max-w-lg rounded-2xl bg-[#202330] border border-[#2E3346] p-6 shadow-2xl">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#EF4444]/15 text-[#EF4444]">
              <AlertTriangle className="w-5 h-5" />
            </div>
            <h2 className="text-lg font-bold text-white">Báo lỗi phát phim</h2>
          </div>
          <button
            onClick={onClose}
            className="rounded-lg p-1.5 text-[#9CA3AF] hover:bg-[#272B3B] hover:text-white transition"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Pre-filled Context Chip */}
        <div className="mb-4 rounded-xl bg-[#272B3B] border border-[#2E3346] p-3 text-sm">
          <p className="font-semibold text-white">{filmTitle}</p>
          <p className="text-xs text-[#9CA3AF] mt-0.5">
            {episodeLabel ? `${episodeLabel} • ` : ''}
            {audioVersion ? `${formatAudioVersion(audioVersion)} • ` : ''}
            {serverLabel || 'Nguồn phát mặc định'}
          </p>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-[#D1D5DB] mb-2">
              Loại sự cố <span className="text-[#EF4444]">*</span>
            </label>
            <div className="grid gap-2">
              {CATEGORIES.map((cat) => {
                const active = category === cat;
                return (
                  <label
                    key={cat}
                    className={`flex items-center gap-3 rounded-xl border px-3.5 py-2.5 text-sm cursor-pointer transition ${
                      active
                        ? 'border-[#F5C542] bg-[#F5C542]/10 text-white font-medium'
                        : 'border-[#2E3346] bg-[#191B24] text-[#D1D5DB] hover:border-[#434A63]'
                    }`}
                  >
                    <input
                      type="radio"
                      name="issueCategory"
                      checked={active}
                      onChange={() => setCategory(cat)}
                      className="accent-[#F5C542]"
                    />
                    <span>{formatIssueCategory(cat)}</span>
                  </label>
                );
              })}
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-[#D1D5DB] mb-1.5">
              Ghi chú thêm (tuỳ chọn, tối đa 500 ký tự)
            </label>
            <textarea
              rows={3}
              maxLength={500}
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Ví dụ: Video bị đứng hình ở phút 12:30 hoặc phụ đề tiếng Việt bị lệch..."
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3.5 py-2.5 text-sm text-white placeholder-[#9CA3AF] outline-none resize-none"
            />
            <p className="text-right text-[11px] text-[#9CA3AF] mt-1">{note.length}/500</p>
          </div>

          <div className="flex justify-end gap-2.5 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="rounded-xl bg-[#272B3B] hover:bg-[#31364A] px-4 py-2.5 text-sm font-medium text-[#D1D5DB] transition cursor-pointer"
            >
              Hủy
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] disabled:opacity-50 px-5 py-2.5 text-sm font-semibold text-[#191B24] transition cursor-pointer"
            >
              {submitting ? 'Đang gửi...' : 'Gửi báo lỗi'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
