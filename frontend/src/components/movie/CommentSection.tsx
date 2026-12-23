import React, { useEffect, useState } from 'react';
import { keepPreviousData, useQuery, useQueryClient } from '@tanstack/react-query';
import { MessageSquare, Eye, Flag, Reply, Star, AlertTriangle, Send } from 'lucide-react';
import { catalogService } from '../../services/catalogService';
import { memberService } from '../../services/memberService';
import { useAuthStore } from '../../store/authStore';
import { toast } from '../../store/toastStore';
import { formatDateTime, getErrorMessage } from '../../utils/format';
import { CommentItem } from '../../types';
import { CursorPaginationBar } from '../common/CursorPaginationBar';
import { useCursorPagination } from '../../hooks/useCursorPagination';

interface CommentSectionProps {
  filmId: string;
  averageRating: number;
  ratingCount: number;
  onRatingUpdated?: () => void;
}

export const CommentSection: React.FC<CommentSectionProps> = ({
  filmId,
  averageRating,
  ratingCount,
  onRatingUpdated,
}) => {
  const { user, openMemberGate } = useAuthStore();
  const queryClient = useQueryClient();

  const [content, setContent] = useState('');
  const [hasSpoiler, setHasSpoiler] = useState(false);
  const [replyingTo, setReplyingTo] = useState<string | null>(null);
  const [replyText, setReplyText] = useState('');
  const [revealedSpoilers, setRevealedSpoilers] = useState<Record<string, boolean>>({});
  const [submitting, setSubmitting] = useState(false);

  // Rating Form
  const [ratingScore, setRatingScore] = useState<number>(9);
  const [reviewText, setReviewText] = useState('');
  const [ratingSubmitting, setRatingSubmitting] = useState(false);

  const pagination = useCursorPagination(false);

  useEffect(() => {
    pagination.reset();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filmId]);

  const { data: commentsPage, isLoading, isFetching } = useQuery({
    queryKey: ['comments', filmId, pagination.cursor, pagination.direction],
    queryFn: () =>
      catalogService.listComments(filmId, {
        cursor: pagination.cursor,
        direction: pagination.direction,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  });

  const { data: ratings = [] } = useQuery({
    queryKey: ['ratings', filmId],
    queryFn: () => catalogService.listRatings(filmId),
  });

  const handlePostComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) {
      openMemberGate('gửi bình luận về bộ phim này');
      return;
    }
    if (user.role !== 'CUSTOMER') {
      toast.warning('Chỉ tài khoản Thành viên (Customer) mới đăng bình luận ở khu vực công khai');
      return;
    }
    if (!content.trim()) {
      toast.warning('Vui lòng nhập nội dung bình luận');
      return;
    }
    setSubmitting(true);
    try {
      await memberService.postComment(filmId, content.trim(), hasSpoiler);
      setContent('');
      setHasSpoiler(false);
      pagination.reset();
      toast.success('Đã đăng bình luận thành công!');
      queryClient.invalidateQueries({ queryKey: ['comments', filmId] });
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handlePostReply = async (parentId: string) => {
    if (!user) {
      openMemberGate('phản hồi bình luận');
      return;
    }
    if (!replyText.trim()) return;
    try {
      await memberService.replyComment(filmId, parentId, replyText.trim(), false);
      setReplyText('');
      setReplyingTo(null);
      toast.success('Đã gửi phản hồi');
      queryClient.invalidateQueries({ queryKey: ['comments', filmId] });
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleFlag = async (commentId: string) => {
    if (!user) {
      openMemberGate('báo cáo bình luận vi phạm');
      return;
    }
    try {
      await memberService.flagComment(commentId);
      toast.info('Đã báo cáo bình luận cho quản trị viên kiểm duyệt');
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleSubmitRating = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) {
      openMemberGate('đánh giá điểm phim');
      return;
    }
    if (user.role !== 'CUSTOMER') {
      toast.warning('Tính năng đánh giá chỉ dành cho Thành viên');
      return;
    }
    setRatingSubmitting(true);
    try {
      await memberService.submitRating(filmId, ratingScore, reviewText.trim() || undefined);
      setReviewText('');
      toast.success(`Đã gửi đánh giá ${ratingScore}/10 thành công!`);
      queryClient.invalidateQueries({ queryKey: ['ratings', filmId] });
      onRatingUpdated?.();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setRatingSubmitting(false);
    }
  };

  const renderComment = (item: CommentItem, isReply = false) => {
    const isMasked = item.hasSpoiler && !revealedSpoilers[item.id];
    return (
      <div
        key={item.id}
        className={`rounded-xl border border-[#2E3346]/80 bg-[#202330] p-4 ${isReply ? 'ml-6 sm:ml-10 mt-2.5 bg-[#191B24]/80' : ''}`}
      >
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-center gap-2.5">
            {item.authorAvatarUrl ? (
              <img src={item.authorAvatarUrl} alt={item.authorName} className="w-8 h-8 rounded-full object-cover" />
            ) : (
              <div className="w-8 h-8 rounded-full bg-[#272B3B] border border-[#2E3346] text-[#F5C542] font-bold text-xs flex items-center justify-center">
                {item.authorName?.[0]?.toUpperCase() || 'U'}
              </div>
            )}
            <div>
              <div className="flex items-center gap-2">
                <span className="text-sm font-semibold text-white">{item.authorName}</span>
                {item.hasSpoiler && (
                  <span className="inline-flex items-center gap-1 rounded-full bg-[#F59E0B]/15 px-2 py-0.5 text-[10px] font-bold text-[#F59E0B]">
                    <AlertTriangle className="w-3 h-3" /> SPOILER
                  </span>
                )}
              </div>
              <p className="text-[11px] text-[#9CA3AF]">{formatDateTime(item.createdAt)}</p>
            </div>
          </div>

          <div className="flex items-center gap-2 text-xs text-[#9CA3AF]">
            {!isReply && (
              <button
                onClick={() => {
                  if (!user) return openMemberGate('phản hồi bình luận');
                  setReplyingTo(replyingTo === item.id ? null : item.id);
                }}
                className="flex items-center gap-1 hover:text-[#F5C542] transition cursor-pointer"
              >
                <Reply className="w-3.5 h-3.5" /> Trả lời
              </button>
            )}
            <button
              onClick={() => handleFlag(item.id)}
              className="flex items-center gap-1 hover:text-[#EF4444] transition cursor-pointer"
              title="Báo cáo vi phạm"
            >
              <Flag className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        <div className="mt-3">
          {isMasked ? (
            <div className="rounded-xl bg-[#272B3B] border border-[#F59E0B]/30 p-3 flex items-center justify-between gap-3">
              <p className="text-xs text-[#F59E0B]">
                Bình luận này chứa nội dung tiết lộ cốt truyện (Spoiler).
              </p>
              <button
                onClick={() => setRevealedSpoilers((prev) => ({ ...prev, [item.id]: true }))}
                className="flex items-center gap-1.5 rounded-lg bg-[#191B24] hover:bg-[#F5C542] hover:text-[#191B24] px-3 py-1.5 text-xs font-semibold text-white transition cursor-pointer shrink-0"
              >
                <Eye className="w-3.5 h-3.5" /> Xem nội dung
              </button>
            </div>
          ) : (
            <p className="text-sm text-[#D1D5DB] leading-relaxed whitespace-pre-wrap">{item.content}</p>
          )}
        </div>

        {replyingTo === item.id && (
          <div className="mt-3 flex gap-2">
            <input
              type="text"
              value={replyText}
              onChange={(e) => setReplyText(e.target.value)}
              placeholder="Viết phản hồi của bạn..."
              className="flex-1 rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3 py-2 text-sm text-white outline-none"
            />
            <button
              onClick={() => handlePostReply(item.id)}
              className="rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] px-4 py-2 text-xs font-bold text-[#191B24] cursor-pointer"
            >
              Gửi
            </button>
          </div>
        )}

        {item.replies && item.replies.length > 0 && (
          <div className="mt-2">{item.replies.map((r) => renderComment(r, true))}</div>
        )}
      </div>
    );
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 mt-8">
      {/* Left 2 cols: Comments */}
      <div className="lg:col-span-2 space-y-5">
        <div className="flex items-center gap-2.5">
          <MessageSquare className="w-5 h-5 text-[#F5C542]" />
          <h3 className="text-lg font-bold text-white">
            Bình luận cộng đồng ({commentsPage?.items.length || 0}{commentsPage?.hasNext ? '+' : ''})
          </h3>
        </div>

        {/* Comment Form */}
        <form onSubmit={handlePostComment} className="rounded-2xl bg-[#202330] border border-[#2E3346] p-4 space-y-3">
          <textarea
            rows={3}
            maxLength={1000}
            value={content}
            onFocus={() => {
              if (!user) openMemberGate('viết bình luận về bộ phim này');
            }}
            onChange={(e) => setContent(e.target.value)}
            placeholder={
              user
                ? 'Chia sẻ cảm nghĩ của bạn về bộ phim (tối đa 1.000 ký tự)...'
                : 'Đăng nhập Thành viên để tham gia bình luận...'
            }
            className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3.5 py-2.5 text-sm text-white placeholder-[#9CA3AF] outline-none resize-none"
          />

          <div className="flex flex-wrap items-center justify-between gap-3">
            <label className="flex items-center gap-2 text-xs text-[#D1D5DB] cursor-pointer">
              <input
                type="checkbox"
                checked={hasSpoiler}
                onChange={(e) => setHasSpoiler(e.target.checked)}
                className="accent-[#F5C542] rounded"
              />
              <span>Chứa nội dung tiết lộ (Spoiler)</span>
            </label>

            <div className="flex items-center gap-3">
              <span className="text-[11px] text-[#9CA3AF]">{content.length}/1000</span>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] disabled:opacity-50 px-4 py-2 text-sm font-semibold text-[#191B24] transition cursor-pointer"
              >
                <Send className="w-4 h-4" /> Gửi bình luận
              </button>
            </div>
          </div>
        </form>

        {/* Comments List */}
        {isLoading ? (
          <div className="text-sm text-[#9CA3AF] py-6 text-center">Đang tải bình luận...</div>
        ) : !commentsPage || commentsPage.items.length === 0 ? (
          <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-8 text-center text-sm text-[#9CA3AF]">
            Chưa có bình luận nào. Hãy là người đầu tiên chia sẻ cảm nhận!
          </div>
        ) : (
          <>
            <div className="space-y-3">{commentsPage.items.map((c) => renderComment(c))}</div>
            <CursorPaginationBar
              pageNumber={pagination.pageNumber}
              hasPrevious={commentsPage.hasPrevious}
              hasNext={commentsPage.hasNext}
              isFetching={isFetching}
              itemCount={commentsPage.items.length}
              itemLabel="bình luận"
              onPrev={() => pagination.goPrev(commentsPage.prevCursor)}
              onNext={() => pagination.goNext(commentsPage.nextCursor)}
            />
          </>
        )}
      </div>

      {/* Right col: Ratings (1-10) */}
      <div className="space-y-4">
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-white flex items-center gap-2">
              <Star className="w-5 h-5 fill-[#F5C542] text-[#F5C542]" /> Đánh giá phim
            </h3>
            <div className="text-right">
              <span className="text-2xl font-extrabold text-[#F5C542]">
                {Number(averageRating || 0).toFixed(1)}
              </span>
              <span className="text-xs text-[#9CA3AF]">/10 ({ratingCount} lượt)</span>
            </div>
          </div>

          <form onSubmit={handleSubmitRating} className="space-y-3 border-t border-[#2E3346] pt-4">
            <div>
              <p className="text-xs font-medium text-[#D1D5DB] mb-2">Chọn điểm của bạn (1 – 10):</p>
              <div className="grid grid-cols-5 gap-1.5">
                {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map((num) => (
                  <button
                    key={num}
                    type="button"
                    onClick={() => setRatingScore(num)}
                    className={`rounded-lg py-1.5 text-xs font-bold transition cursor-pointer ${
                      ratingScore === num
                        ? 'bg-[#F5C542] text-[#191B24]'
                        : 'bg-[#272B3B] text-[#D1D5DB] hover:bg-[#31364A]'
                    }`}
                  >
                    {num} ★
                  </button>
                ))}
              </div>
            </div>

            <textarea
              rows={2}
              maxLength={1000}
              value={reviewText}
              onChange={(e) => setReviewText(e.target.value)}
              placeholder="Nhận xét ngắn gọn (không bắt buộc)..."
              className="w-full rounded-xl bg-[#191B24] border border-[#2E3346] focus:border-[#F5C542] px-3 py-2 text-xs text-white placeholder-[#9CA3AF] outline-none resize-none"
            />

            <button
              type="submit"
              disabled={ratingSubmitting}
              className="w-full rounded-xl bg-[#F5C542] hover:bg-[#E5B32E] py-2 text-sm font-semibold text-[#191B24] transition cursor-pointer"
            >
              {ratingSubmitting ? 'Đang lưu...' : `Gửi đánh giá (${ratingScore}/10)`}
            </button>
          </form>

          {ratings.length > 0 && (
            <div className="border-t border-[#2E3346] pt-3 space-y-2.5 max-h-72 overflow-y-auto">
              {ratings.slice(0, 6).map((r) => (
                <div key={r.id} className="rounded-xl bg-[#191B24] p-3 border border-[#2E3346]/60">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold text-white">{r.authorName}</span>
                    <span className="font-bold text-[#F5C542]">{r.score}/10 ★</span>
                  </div>
                  {r.reviewText && <p className="mt-1 text-xs text-[#D1D5DB]">{r.reviewText}</p>}
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
