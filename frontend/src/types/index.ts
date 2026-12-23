export type RoleType = 'CUSTOMER' | 'STAFF';
export type AccountStatus = 'ACTIVE' | 'LOCKED';
export type FilmFormat = 'MOVIE' | 'SERIES';
export type ReleaseStatus = 'UPCOMING' | 'ONGOING' | 'COMPLETED';
export type Visibility = 'DRAFT' | 'PUBLISHED' | 'HIDDEN';
export type EpisodeStatus = 'DRAFT' | 'PUBLISHED';
export type AudioVersion = 'VIETSUB' | 'THUYET_MINH' | 'LONG_TIENG';
export type CommentStatus = 'PUBLISHED' | 'FLAGGED' | 'HIDDEN' | 'DELETED';
export type IssueCategory = 'VIDEO_NOT_LOADING' | 'SUBTITLE_ISSUE' | 'WRONG_EPISODE' | 'AUDIO_ISSUE' | 'OTHER';
export type IssueStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'REJECTED';
export type PersonRoleType = 'ACTOR' | 'DIRECTOR' | 'BOTH';
export type CreditRole = 'ACTOR' | 'DIRECTOR';

export interface ApiResponse<T> {
  code: number;
  message: string;
  result: T;
}

export type CursorDirection = 'NEXT' | 'PREV';

export interface CursorPageResponse<T> {
  items: T[];
  size: number;
  nextCursor: string | null;
  prevCursor: string | null;
  hasNext: boolean;
  hasPrevious: boolean;
}

export interface CursorQueryParams {
  cursor?: string | null;
  size?: number;
  direction?: CursorDirection;
}

export interface UserProfile {
  id: string;
  keycloakId: string;
  email: string;
  firstName: string;
  lastName: string;
  fullName: string;
  avatarUrl?: string;
  gender?: string;
  role: RoleType;
  accountStatus: AccountStatus;
  isMuted: boolean;
  mutedUntil?: string;
  createdAt: string;
  updatedAt: string;
}

export interface AuthTokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: UserProfile;
}

export interface Taxonomy {
  id: string;
  name: string;
  slug: string;
  description?: string;
  displayOrder: number;
  isHidden: boolean;
  filmCount?: number;
}

export interface TaxonomyTree {
  genres: Taxonomy[];
  countries: Taxonomy[];
  topics: Taxonomy[];
}

export interface FilmSummary {
  id: string;
  viTitle: string;
  originalTitle?: string;
  slug: string;
  format: FilmFormat;
  releaseYear?: number;
  durationMinutes?: number;
  ageRating?: string;
  qualityBadge?: string;
  releaseStatus: ReleaseStatus;
  totalPlannedEpisodes?: number;
  publishedEpisodeCount?: number;
  episodeProgressBadge?: string;
  visibility: Visibility;
  posterUrl?: string;
  backdropUrl?: string;
  averageRating: number;
  viewCount: number;
  audioVersions: string[];
  genres: Taxonomy[];
  countries: Taxonomy[];
  topics: Taxonomy[];
  updatedAt?: string;
}

export interface Episode {
  id: string;
  seasonId: string;
  episodeNumber: number;
  title: string;
  durationMinutes?: number;
  airDate?: string;
  status: EpisodeStatus;
  activeServerCount: number;
}

export interface Season {
  id: string;
  filmId: string;
  seasonNumber: number;
  title?: string;
  releaseYear?: number;
  episodes: Episode[];
}

export interface FilmCredit {
  personId: string;
  fullName: string;
  originalName?: string;
  portraitUrl?: string;
  role: CreditRole;
  characterName?: string;
  billingOrder: number;
}

export interface FilmDetail extends FilmSummary {
  synopsis?: string;
  trailerUrl?: string;
  ratingCount: number;
  hasActiveStream: boolean;
  credits: FilmCredit[];
  seasons: Season[];
  recommendedFilms: FilmSummary[];
  createdAt?: string;
}

export interface StreamingSource {
  id: string;
  filmId?: string;
  episodeId?: string;
  audioVersion: AudioVersion;
  serverLabel: string;
  streamUrl: string;
  qualityTier?: string;
  priorityOrder: number;
  isActive: boolean;
}

export interface Subtitle {
  id: string;
  filmId?: string;
  episodeId?: string;
  languageLabel: string;
  fileUrl: string;
  format: 'VTT' | 'SRT';
  isDefault: boolean;
}

export interface PlaybackResponse {
  filmId: string;
  episodeId?: string;
  filmTitle: string;
  episodeTitle?: string;
  playable: boolean;
  trailerUrl?: string;
  sources: StreamingSource[];
  sourcesByAudioVersion: Record<string, StreamingSource[]>;
  subtitles: Subtitle[];
}

export interface HomepageBanner {
  id: string;
  filmId: string;
  filmSlug: string;
  filmViTitle: string;
  filmOriginalTitle?: string;
  filmSynopsis?: string;
  qualityBadge?: string;
  ageRating?: string;
  releaseYear?: number;
  format?: FilmFormat;
  averageRating?: number;
  audioVersions?: string[];
  genreNames?: string[];
  tagline?: string;
  bannerImageUrl: string;
  displayOrder: number;
  startAt?: string;
  endAt?: string;
  isActive: boolean;
}

export interface HomepageSection {
  key: string;
  title: string;
  linkUrl: string;
  films: FilmSummary[];
}

export interface RankingItem {
  rank: number;
  id: string;
  slug: string;
  title: string;
  subtitle?: string;
  posterUrl?: string;
  metricValue: number;
  metricLabel: string;
}

export interface HomepageResponse {
  heroBanners: HomepageBanner[];
  featuredTopics: Taxonomy[];
  carousels: HomepageSection[];
  topTrending: RankingItem[];
  topCommented: RankingItem[];
  topFavorited: RankingItem[];
  hotGenres: Taxonomy[];
}

export interface SuggestionDto {
  id: string;
  type: 'FILM' | 'PERSON';
  title: string;
  subtitle?: string;
  slug?: string;
  imageUrl?: string;
  releaseYear?: number;
  qualityBadge?: string;
}

export interface Person {
  id: string;
  fullName: string;
  originalName?: string;
  roleType: PersonRoleType;
  portraitUrl?: string;
  nationality?: string;
  birthDate?: string;
  biography?: string;
  filmCount?: number;
}

export interface PersonFilmographyResponse {
  person: Person;
  credits: {
    film: FilmSummary;
    role: CreditRole;
    characterName?: string;
  }[];
}

export interface SearchResponse {
  keyword: string;
  films: CursorPageResponse<FilmSummary>;
  people: Person[];
}

export interface Watchlist {
  id: string;
  name: string;
  filmCount: number;
  films: FilmSummary[];
  createdAt: string;
  updatedAt: string;
}

export interface WatchHistory {
  id: string;
  filmId: string;
  filmSlug: string;
  filmViTitle: string;
  filmOriginalTitle?: string;
  posterUrl?: string;
  backdropUrl?: string;
  episodeId?: string;
  episodeNumber?: number;
  episodeTitle?: string;
  lastTimestampSeconds: number;
  durationMinutes?: number;
  progressPercent: number;
  lastWatchedAt: string;
}

export interface CommentItem {
  id: string;
  filmId: string;
  filmTitle?: string;
  parentCommentId?: string;
  authorId: string;
  authorName: string;
  authorAvatarUrl?: string;
  authorRole?: string;
  content: string;
  hasSpoiler: boolean;
  status: CommentStatus;
  createdAt: string;
  replies: CommentItem[];
}

export interface RatingItem {
  id: string;
  filmId: string;
  userId: string;
  authorName: string;
  score: number;
  reviewText?: string;
  updatedFilmAverageRating?: number;
  updatedAt: string;
}

export interface IssueReport {
  id: string;
  reporterUserId?: string;
  reporterEmail?: string;
  reporterName?: string;
  filmId: string;
  filmSlug?: string;
  filmViTitle: string;
  episodeId?: string;
  episodeNumber?: number;
  episodeTitle?: string;
  streamingSourceId?: string;
  serverLabel?: string;
  audioVersion?: string;
  streamUrl?: string;
  issueCategory: IssueCategory;
  note?: string;
  status: IssueStatus;
  resolutionNote?: string;
  resolvedByStaffId?: string;
  resolvedByStaffName?: string;
  createdAt: string;
  resolvedAt?: string;
}

export interface CommentModerationItem {
  id: string;
  filmId: string;
  filmTitle: string;
  filmSlug: string;
  authorId: string;
  authorName: string;
  authorEmail: string;
  authorIsMuted: boolean;
  authorMutedUntil?: string;
  content: string;
  hasSpoiler: boolean;
  status: CommentStatus;
  createdAt: string;
}

export interface AuditLog {
  id: string;
  staffUserId: string;
  staffName: string;
  staffEmail: string;
  actionType: string;
  targetEntity: string;
  targetEntityId: string;
  reason: string;
  createdAt: string;
}

export interface CustomerDetail {
  profile: UserProfile;
  favoritesCount: number;
  watchlistsCount: number;
  commentsCount: number;
  recentComments: CommentItem[];
  recentIssueReports: IssueReport[];
}

export interface DashboardKpiResponse {
  totalPublishedFilms: number;
  totalDraftFilms: number;
  totalPublishedEpisodes: number;
  totalRegisteredCustomers: number;
  openIssueReports: number;
  flaggedComments: number;
  totalViews: number;
  recentOpenIssues: IssueReport[];
  recentFilms: FilmSummary[];
  recentCustomers: UserProfile[];
  recentAuditLogs: AuditLog[];
}
