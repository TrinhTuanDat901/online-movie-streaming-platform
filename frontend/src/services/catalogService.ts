import { apiClient } from './apiClient';
import {
  ApiResponse,
  CommentItem,
  CursorDirection,
  CursorPageResponse,
  CursorQueryParams,
  FilmDetail,
  FilmSummary,
  HomepageResponse,
  IssueCategory,
  PersonFilmographyResponse,
  PlaybackResponse,
  RatingItem,
  SearchResponse,
  SuggestionDto,
  TaxonomyTree,
} from '../types';

export interface FilmFilterParams extends CursorQueryParams {
  format?: string;
  genre?: string;
  country?: string;
  topic?: string;
  year?: number | string;
  audioVersion?: string;
  ageRating?: string;
  sort?: string;
}

function buildCursorParams(params: Record<string, unknown>): Record<string, unknown> {
  const clean: Record<string, unknown> = {};
  for (const [key, value] of Object.entries(params)) {
    if (value !== '' && value !== undefined && value !== null) {
      clean[key] = value;
    }
  }
  if (!clean.cursor) {
    delete clean.direction;
  }
  return clean;
}

export const catalogService = {
  async getHomepage(): Promise<HomepageResponse> {
    const { data } = await apiClient.get<ApiResponse<HomepageResponse>>('/api/v1/public/homepage');
    return data.result;
  },

  async getTaxonomies(type?: string): Promise<TaxonomyTree> {
    const { data } = await apiClient.get<ApiResponse<TaxonomyTree>>('/api/v1/taxonomies', {
      params: type ? { type } : undefined,
    });
    return data.result;
  },

  async listFilms(params: FilmFilterParams): Promise<CursorPageResponse<FilmSummary>> {
    const cleanParams = buildCursorParams({ size: 20, ...params });
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<FilmSummary>>>('/api/v1/films', {
      params: cleanParams,
    });
    return data.result;
  },

  async searchFilms(keyword: string, params: FilmFilterParams = {}): Promise<SearchResponse> {
    const cleanParams = buildCursorParams({ keyword, size: 20, ...params });
    const { data } = await apiClient.get<ApiResponse<SearchResponse>>('/api/v1/films/search', {
      params: cleanParams,
    });
    return data.result;
  },

  async autocomplete(keyword: string, limit = 8): Promise<SuggestionDto[]> {
    if (!keyword.trim()) return [];
    const { data } = await apiClient.get<ApiResponse<SuggestionDto[]>>('/api/v1/films/autocomplete', {
      params: { keyword: keyword.trim(), limit },
    });
    return data.result;
  },

  async getFilmDetail(slug: string): Promise<FilmDetail> {
    const { data } = await apiClient.get<ApiResponse<FilmDetail>>(`/api/v1/films/${slug}`);
    return data.result;
  },

  async getPlayback(filmId: string, episodeId?: string): Promise<PlaybackResponse> {
    const { data } = await apiClient.get<ApiResponse<PlaybackResponse>>(`/api/v1/films/${filmId}/streams`, {
      params: episodeId ? { episodeId } : undefined,
    });
    return data.result;
  },

  async getPersonFilmography(personId: string): Promise<PersonFilmographyResponse> {
    const { data } = await apiClient.get<ApiResponse<PersonFilmographyResponse>>(`/api/v1/people/${personId}`);
    return data.result;
  },

  async listComments(
    filmId: string,
    params: { cursor?: string | null; size?: number; direction?: CursorDirection } = {}
  ): Promise<CursorPageResponse<CommentItem>> {
    const cleanParams = buildCursorParams({ size: 20, ...params });
    const { data } = await apiClient.get<ApiResponse<CursorPageResponse<CommentItem>>>(
      `/api/v1/films/${filmId}/comments`,
      { params: cleanParams }
    );
    return data.result;
  },

  async listRatings(filmId: string): Promise<RatingItem[]> {
    const { data } = await apiClient.get<ApiResponse<RatingItem[]>>(`/api/v1/films/${filmId}/ratings`);
    return data.result;
  },

  async submitIssueReport(payload: {
    filmId: string;
    episodeId?: string;
    streamingSourceId?: string;
    issueCategory: IssueCategory;
    note?: string;
  }) {
    const { data } = await apiClient.post('/api/v1/issue-reports', payload);
    return data;
  },
};
