import { apiClient } from './apiClient';
import {
  ApiResponse,
  AuditLog,
  CommentModerationItem,
  CursorPageResponse,
  CursorQueryParams,
  CustomerDetail,
  DashboardKpiResponse,
  Episode,
  FilmDetail,
  FilmSummary,
  HomepageBanner,
  IssueReport,
  Person,
  PlaybackResponse,
  Season,
  StreamingSource,
  Subtitle,
  Taxonomy,
  UserProfile,
} from '../types';

function cleanQuery(params: Record<string, unknown>, defaultSize = 20): Record<string, unknown> {
  const clean: Record<string, unknown> = { size: defaultSize };
  for (const [k, v] of Object.entries(params)) {
    if (v !== '' && v !== undefined && v !== null) {
      clean[k] = v;
    }
  }
  if (!clean.cursor) {
    delete clean.direction;
  }
  return clean;
}

export const staffService = {
  async getKpis(): Promise<DashboardKpiResponse> {
    const { data } = await apiClient.get<ApiResponse<DashboardKpiResponse>>('/api/v1/staff/dashboard/kpis');
    return data.result;
  },

  async getAuditLogs(params: CursorQueryParams = {}): Promise<CursorPageResponse<AuditLog>> {
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<AuditLog>>>('/api/v1/staff/audit-logs', {
      params: cleanQuery({ ...params }, 20),
    });
    return data.result;
  },

  // Customers
  async listCustomers(params: { keyword?: string; status?: string } & CursorQueryParams) {
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<UserProfile>>>('/api/v1/staff/customers', {
      params: cleanQuery({ ...params }, 20),
    });
    return data.result;
  },

  async getCustomerDetail(id: string): Promise<CustomerDetail> {
    const { data } = await apiClient.get<ApiResponse<CustomerDetail>>(`/api/v1/staff/customers/${id}`);
    return data.result;
  },

  async createCustomer(payload: {
    firstName: string;
    lastName: string;
    email: string;
    password: string;
    gender?: string;
  }) {
    const { data } = await apiClient.post<ApiResponse<UserProfile>>('/api/v1/staff/customers', payload);
    return data.result;
  },

  async updateCustomer(id: string, payload: { firstName: string; lastName: string; gender?: string }) {
    const { data } = await apiClient.put<ApiResponse<UserProfile>>(`/api/v1/staff/customers/${id}`, payload);
    return data.result;
  },

  async updateCustomerStatus(id: string, accountStatus: 'ACTIVE' | 'LOCKED', reason: string) {
    const { data } = await apiClient.patch<ApiResponse<void>>(`/api/v1/staff/customers/${id}/status`, {
      accountStatus,
      reason,
    });
    return data.message;
  },

  async resetCustomerPassword(id: string) {
    const { data } = await apiClient.post<ApiResponse<void>>(`/api/v1/staff/customers/${id}/reset-password`);
    return data.message;
  },

  // Films & Media
  async listFilms(params: { keyword?: string; format?: string; visibility?: string } & CursorQueryParams) {
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<FilmSummary>>>('/api/v1/staff/films', {
      params: cleanQuery({ ...params }, 20),
    });
    return data.result;
  },

  async getFilm(id: string): Promise<FilmDetail> {
    const { data } = await apiClient.get<ApiResponse<FilmDetail>>(`/api/v1/staff/films/${id}`);
    return data.result;
  },

  async saveFilm(id: string | null, payload: Record<string, unknown>, poster?: File | null, backdrop?: File | null) {
    if (poster || backdrop) {
      const form = new FormData();
      form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
      if (poster) form.append('poster', poster);
      if (backdrop) form.append('backdrop', backdrop);
      const url = id ? `/api/v1/staff/films/${id}` : '/api/v1/staff/films';
      const { data } = id
        ? await apiClient.put<ApiResponse<FilmDetail>>(url, form)
        : await apiClient.post<ApiResponse<FilmDetail>>(url, form);
      return data.result;
    }
    const { data } = id
      ? await apiClient.put<ApiResponse<FilmDetail>>(`/api/v1/staff/films/${id}`, payload)
      : await apiClient.post<ApiResponse<FilmDetail>>('/api/v1/staff/films', payload);
    return data.result;
  },

  async publishFilm(id: string, visibility?: string) {
    await apiClient.patch(`/api/v1/staff/films/${id}/publish`, null, {
      params: visibility ? { visibility } : undefined,
    });
  },

  async archiveFilm(id: string) {
    await apiClient.delete(`/api/v1/staff/films/${id}`);
  },

  async getSeasons(filmId: string): Promise<Season[]> {
    const { data } = await apiClient.get<ApiResponse<Season[]>>(`/api/v1/staff/films/${filmId}/seasons`);
    return data.result;
  },

  async saveSeason(filmId: string, payload: { id?: string; seasonNumber: number; title?: string; releaseYear?: number }) {
    const { data } = await apiClient.post<ApiResponse<Season>>(`/api/v1/staff/films/${filmId}/seasons`, payload);
    return data.result;
  },

  async deleteSeason(seasonId: string) {
    await apiClient.delete(`/api/v1/staff/seasons/${seasonId}`);
  },

  async saveEpisode(
    seasonId: string,
    payload: { id?: string; episodeNumber: number; title: string; durationMinutes?: number; airDate?: string; status: string }
  ) {
    const { data } = await apiClient.post<ApiResponse<Episode>>(`/api/v1/staff/seasons/${seasonId}/episodes`, payload);
    return data.result;
  },

  async deleteEpisode(episodeId: string) {
    await apiClient.delete(`/api/v1/staff/episodes/${episodeId}`);
  },

  async getMedia(filmId: string, episodeId?: string): Promise<PlaybackResponse> {
    const { data } = await apiClient.get<ApiResponse<PlaybackResponse>>('/api/v1/staff/media', {
      params: { filmId, ...(episodeId ? { episodeId } : {}) },
    });
    return data.result;
  },

  async saveStreamingSource(payload: Record<string, unknown>): Promise<StreamingSource> {
    const { data } = await apiClient.post<ApiResponse<StreamingSource>>('/api/v1/staff/streaming-sources', payload);
    return data.result;
  },

  async deleteStreamingSource(id: string) {
    await apiClient.delete(`/api/v1/staff/streaming-sources/${id}`);
  },

  async uploadSubtitle(params: {
    filmId?: string;
    episodeId?: string;
    languageLabel: string;
    isDefault: boolean;
    file: File;
  }): Promise<Subtitle> {
    const form = new FormData();
    form.append('file', params.file);
    const { data } = await apiClient.post<ApiResponse<Subtitle>>('/api/v1/staff/subtitles', form, {
      params: {
        ...(params.filmId ? { filmId: params.filmId } : {}),
        ...(params.episodeId ? { episodeId: params.episodeId } : {}),
        languageLabel: params.languageLabel,
        isDefault: params.isDefault,
      },
    });
    return data.result;
  },

  async deleteSubtitle(id: string) {
    await apiClient.delete(`/api/v1/staff/subtitles/${id}`);
  },

  // Taxonomies & Banners
  async listTaxonomies(type: 'genres' | 'countries' | 'topics'): Promise<Taxonomy[]> {
    const { data } = await apiClient.get<ApiResponse<Taxonomy[]>>(`/api/v1/staff/taxonomies/${type}`);
    return data.result;
  },

  async saveTaxonomy(type: 'genres' | 'countries' | 'topics', id: string | null, payload: Record<string, unknown>) {
    const { data } = id
      ? await apiClient.put<ApiResponse<Taxonomy>>(`/api/v1/staff/taxonomies/${type}/${id}`, payload)
      : await apiClient.post<ApiResponse<Taxonomy>>(`/api/v1/staff/taxonomies/${type}`, payload);
    return data.result;
  },

  async deleteTaxonomy(type: 'genres' | 'countries' | 'topics', id: string) {
    await apiClient.delete(`/api/v1/staff/taxonomies/${type}/${id}`);
  },

  async listBanners(): Promise<HomepageBanner[]> {
    const { data } = await apiClient.get<ApiResponse<HomepageBanner[]>>('/api/v1/staff/banners');
    return data.result;
  },

  async saveBanner(id: string | null, payload: Record<string, unknown>, bannerFile?: File | null) {
    if (bannerFile) {
      const form = new FormData();
      form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
      form.append('bannerFile', bannerFile);
      const url = id ? `/api/v1/staff/banners/${id}` : '/api/v1/staff/banners';
      const { data } = id
        ? await apiClient.put<ApiResponse<HomepageBanner>>(url, form)
        : await apiClient.post<ApiResponse<HomepageBanner>>(url, form);
      return data.result;
    }
    const { data } = id
      ? await apiClient.put<ApiResponse<HomepageBanner>>(`/api/v1/staff/banners/${id}`, payload)
      : await apiClient.post<ApiResponse<HomepageBanner>>('/api/v1/staff/banners', payload);
    return data.result;
  },

  async deleteBanner(id: string) {
    await apiClient.delete(`/api/v1/staff/banners/${id}`);
  },

  // People
  async listPeople(params: { keyword?: string } & CursorQueryParams = {}): Promise<CursorPageResponse<Person>> {
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<Person>>>('/api/v1/staff/people', {
      params: cleanQuery({ ...params }, 20),
    });
    return data.result;
  },

  async savePerson(id: string | null, payload: Record<string, unknown>, portrait?: File | null) {
    if (portrait) {
      const form = new FormData();
      form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
      form.append('portrait', portrait);
      const url = id ? `/api/v1/staff/people/${id}` : '/api/v1/staff/people';
      const { data } = id
        ? await apiClient.put<ApiResponse<Person>>(url, form)
        : await apiClient.post<ApiResponse<Person>>(url, form);
      return data.result;
    }
    const { data } = id
      ? await apiClient.put<ApiResponse<Person>>(`/api/v1/staff/people/${id}`, payload)
      : await apiClient.post<ApiResponse<Person>>('/api/v1/staff/people', payload);
    return data.result;
  },

  async deletePerson(id: string) {
    await apiClient.delete(`/api/v1/staff/people/${id}`);
  },

  async linkCredits(personId: string, credits: { filmId: string; role: string; characterName?: string; billingOrder?: number }[]) {
    await apiClient.put(`/api/v1/staff/people/${personId}/credits`, credits);
  },

  // Issues
  async listIssues(params: { status?: string; category?: string } & CursorQueryParams) {
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<IssueReport>>>('/api/v1/staff/issue-reports', {
      params: cleanQuery({ ...params }, 20),
    });
    return data.result;
  },

  async triageIssue(id: string) {
    const { data } = await apiClient.patch<ApiResponse<IssueReport>>(`/api/v1/staff/issue-reports/${id}/triage`);
    return data.result;
  },

  async resolveIssue(id: string, status: 'RESOLVED' | 'REJECTED', resolutionNote: string) {
    const { data } = await apiClient.patch<ApiResponse<IssueReport>>(`/api/v1/staff/issue-reports/${id}/resolve`, {
      status,
      resolutionNote,
    });
    return data.result;
  },

  async bulkResolveIssues(sourceId: string, status: 'RESOLVED' | 'REJECTED', resolutionNote: string) {
    const { data } = await apiClient.post<ApiResponse<number>>(
      `/api/v1/staff/issue-reports/bulk-resolve/${sourceId}`,
      { status, resolutionNote }
    );
    return data.result;
  },

  // Moderation
  async listModerationComments(params: { status?: string; keyword?: string } & CursorQueryParams) {
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<CommentModerationItem>>>(
      '/api/v1/staff/moderation/comments',
      { params: cleanQuery({ ...params }, 20) }
    );
    return data.result;
  },

  async moderateComment(commentId: string, action: string, reason: string, removeLinkedRating = false) {
    const { data } = await apiClient.patch(`/api/v1/staff/moderation/comments/${commentId}`, {
      action,
      reason,
      removeLinkedRating,
    });
    return data.result;
  },

  async muteCustomer(userId: string, payload: { mutedUntil?: string; unmute?: boolean; reason: string }) {
    const { data } = await apiClient.patch(`/api/v1/staff/moderation/customers/${userId}/mute`, payload);
    return data.message;
  },

  // Staff Own Profile
  async updateStaffProfile(payload: { firstName: string; lastName: string; gender?: string }): Promise<UserProfile> {
    const { data } = await apiClient.put<ApiResponse<UserProfile>>('/api/v1/staff/profile', payload);
    return data.result;
  },

  async uploadStaffAvatar(file: File): Promise<string> {
    const form = new FormData();
    form.append('file', file);
    const { data } = await apiClient.post<ApiResponse<string>>('/api/v1/staff/profile/avatar', form);
    return data.result;
  },

  async changeStaffPassword(currentPassword: string, newPassword: string): Promise<string> {
    const { data } = await apiClient.post<ApiResponse<void>>('/api/v1/staff/profile/change-password', {
      currentPassword,
      newPassword,
    });
    return data.message;
  },
};
