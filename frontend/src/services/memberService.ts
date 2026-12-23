import { apiClient } from './apiClient';
import {
  ApiResponse,
  CommentItem,
  CursorPageResponse,
  CursorQueryParams,
  FilmSummary,
  RatingItem,
  UserProfile,
  WatchHistory,
  Watchlist,
} from '../types';

function cleanCursorParams(params: CursorQueryParams, defaultSize = 20): Record<string, unknown> {
  const out: Record<string, unknown> = { size: params.size ?? defaultSize };
  if (params.cursor) {
    out.cursor = params.cursor;
    if (params.direction) out.direction = params.direction;
  }
  return out;
}

export const memberService = {
  async updateProfile(payload: { firstName: string; lastName: string; gender?: string }): Promise<UserProfile> {
    const { data } = await apiClient.put<ApiResponse<UserProfile>>('/api/v1/me', payload);
    return data.result;
  },

  async uploadAvatar(file: File): Promise<string> {
    const form = new FormData();
    form.append('file', file);
    const { data } = await apiClient.post<ApiResponse<string>>('/api/v1/me/avatar', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data.result;
  },

  async changePassword(currentPassword: string, newPassword: string): Promise<string> {
    const { data } = await apiClient.post<ApiResponse<void>>('/api/v1/me/change-password', {
      currentPassword,
      newPassword,
    });
    return data.message;
  },

  async getFavorites(params: CursorQueryParams = {}): Promise<CursorPageResponse<FilmSummary>> {
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<FilmSummary>>>('/api/v1/favorites', {
      params: cleanCursorParams(params, 20),
    });
    return data.result;
  },

  async checkFavorite(filmId: string): Promise<boolean> {
    const { data } = await apiClient.get<ApiResponse<{ favorited: boolean }>>(`/api/v1/favorites/${filmId}/check`);
    return data.result.favorited;
  },

  async addFavorite(filmId: string): Promise<void> {
    await apiClient.post(`/api/v1/favorites/${filmId}`);
  },

  async removeFavorite(filmId: string): Promise<void> {
    await apiClient.delete(`/api/v1/favorites/${filmId}`);
  },

  async getWatchlists(): Promise<Watchlist[]> {
    const { data } = await apiClient.get<ApiResponse<Watchlist[]>>('/api/v1/watchlists');
    return data.result;
  },

  async createWatchlist(name: string): Promise<Watchlist> {
    const { data } = await apiClient.post<ApiResponse<Watchlist>>('/api/v1/watchlists', { name });
    return data.result;
  },

  async renameWatchlist(id: string, name: string): Promise<Watchlist> {
    const { data } = await apiClient.put<ApiResponse<Watchlist>>(`/api/v1/watchlists/${id}`, { name });
    return data.result;
  },

  async deleteWatchlist(id: string): Promise<void> {
    await apiClient.delete(`/api/v1/watchlists/${id}`);
  },

  async toggleFilmInWatchlist(watchlistId: string, filmId: string): Promise<boolean> {
    const { data } = await apiClient.post<ApiResponse<{ added: boolean }>>(
      `/api/v1/watchlists/${watchlistId}/films/${filmId}`
    );
    return data.result.added;
  },

  async getWatchHistory(params: CursorQueryParams = {}): Promise<CursorPageResponse<WatchHistory>> {
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<WatchHistory>>>('/api/v1/watch-history', {
      params: cleanCursorParams(params, 20),
    });
    return data.result;
  },

  async upsertWatchProgress(payload: {
    filmId: string;
    episodeId?: string;
    lastTimestampSeconds: number;
    progressPercent: number;
  }): Promise<WatchHistory> {
    const { data } = await apiClient.put<ApiResponse<WatchHistory>>('/api/v1/watch-history', payload);
    return data.result;
  },

  async removeWatchHistory(filmId: string): Promise<void> {
    await apiClient.delete(`/api/v1/watch-history/${filmId}`);
  },

  async postComment(filmId: string, content: string, hasSpoiler: boolean): Promise<CommentItem> {
    const { data } = await apiClient.post<ApiResponse<CommentItem>>(`/api/v1/films/${filmId}/comments`, {
      content,
      hasSpoiler,
    });
    return data.result;
  },

  async replyComment(filmId: string, parentId: string, content: string, hasSpoiler: boolean): Promise<CommentItem> {
    const { data } = await apiClient.post<ApiResponse<CommentItem>>(
      `/api/v1/films/${filmId}/comments/${parentId}/replies`,
      { content, hasSpoiler }
    );
    return data.result;
  },

  async flagComment(commentId: string): Promise<void> {
    await apiClient.post(`/api/v1/comments/${commentId}/flag`);
  },

  async submitRating(filmId: string, score: number, reviewText?: string): Promise<RatingItem> {
    const { data } = await apiClient.post<ApiResponse<RatingItem>>(`/api/v1/films/${filmId}/ratings`, {
      score,
      reviewText,
    });
    return data.result;
  },
};
