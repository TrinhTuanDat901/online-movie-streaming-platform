-- ============================================================================
-- ONLINE MOVIE STREAMING PLATFORM - CORE RELATIONAL DATABASE SCHEMA
-- Target DBMS : PostgreSQL 15+ (Recommended for Spring Boot + Keycloak + Docker)
-- Reference   : Software Requirements & Design Specification (RDS) - Section III.4
-- Total Tables: 24 physical tables (5 domains)
-- Notes       :
--   1. Passwords & IAM credentials are stored exclusively in Keycloak's internal DB.
--   2. Media assets (posters, banners, portraits, avatars) & subtitles (.vtt/.srt)
--      are stored in Object Storage (MinIO/S3/R2); only canonical URLs live here.
--   3. Homepage caching, CommentRateLimiter, and instant LOCKED checks run on Redis.
--   4. Full-text Vietnamese search & autocomplete run on Meilisearch / Elasticsearch.
-- ============================================================================

-- Ensure UUID generation function is available
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ============================================================================
-- HELPER FUNCTION: Auto-update updated_at timestamp on row modification
-- ============================================================================
CREATE OR REPLACE FUNCTION fn_set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ============================================================================
-- 1. USERS & IDENTITY SYNC (Section 4.2.1)
-- ============================================================================

CREATE TABLE user_profiles (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    keycloak_id    VARCHAR(255) NOT NULL UNIQUE,
    email          VARCHAR(254) NOT NULL UNIQUE,
    first_name     VARCHAR(50)  NOT NULL,
    last_name      VARCHAR(50)  NOT NULL,
    avatar_url     VARCHAR(2048),
    gender         VARCHAR(20),
    role           VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER'
                   CONSTRAINT chk_user_profiles_role CHECK (role IN ('CUSTOMER', 'STAFF')),
    account_status VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
                   CONSTRAINT chk_user_profiles_status CHECK (account_status IN ('ACTIVE', 'LOCKED')),
    is_muted       BOOLEAN      NOT NULL DEFAULT FALSE,
    muted_until    TIMESTAMP,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_user_profiles_updated_at
    BEFORE UPDATE ON user_profiles
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_user_profiles_role_status ON user_profiles (role, account_status);

-- ============================================================================
-- 2. CATALOG & MEDIA (Section 4.2.2)
-- ============================================================================

CREATE TABLE films (
    id                     UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    vi_title               VARCHAR(200)  NOT NULL,
    original_title         VARCHAR(200),
    slug                   VARCHAR(150)  NOT NULL UNIQUE
                           CONSTRAINT chk_films_slug CHECK (slug ~ '^[a-z0-9-]+$'),
    format                 VARCHAR(20)   NOT NULL
                           CONSTRAINT chk_films_format CHECK (format IN ('MOVIE', 'SERIES')),
    synopsis               TEXT,
    release_year           INT
                           CONSTRAINT chk_films_release_year CHECK (release_year BETWEEN 1900 AND 2100),
    duration_minutes       INT
                           CONSTRAINT chk_films_duration CHECK (duration_minutes > 0),
    age_rating             VARCHAR(20),
    quality_badge          VARCHAR(20),
    release_status         VARCHAR(20)   NOT NULL DEFAULT 'UPCOMING'
                           CONSTRAINT chk_films_release_status CHECK (release_status IN ('UPCOMING', 'ONGOING', 'COMPLETED')),
    total_planned_episodes INT
                           CONSTRAINT chk_films_total_episodes CHECK (total_planned_episodes >= 1),
    visibility             VARCHAR(20)   NOT NULL DEFAULT 'DRAFT'
                           CONSTRAINT chk_films_visibility CHECK (visibility IN ('DRAFT', 'PUBLISHED', 'HIDDEN')),
    poster_url             VARCHAR(2048),
    backdrop_url           VARCHAR(2048),
    trailer_url            VARCHAR(2048),
    average_rating         NUMERIC(3, 1) NOT NULL DEFAULT 0.0
                           CONSTRAINT chk_films_avg_rating CHECK (average_rating BETWEEN 0.0 AND 10.0),
    view_count             BIGINT        NOT NULL DEFAULT 0
                           CONSTRAINT chk_films_view_count CHECK (view_count >= 0),
    is_deleted             BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at             TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_films_updated_at
    BEFORE UPDATE ON films
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_films_public_listing ON films (visibility, is_deleted, updated_at DESC);
CREATE INDEX idx_films_top_views      ON films (visibility, is_deleted, view_count DESC);
CREATE INDEX idx_films_format_year    ON films (format, release_year) WHERE visibility = 'PUBLISHED' AND is_deleted = FALSE;

CREATE TABLE seasons (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    film_id       UUID         NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    season_number INT          NOT NULL CONSTRAINT chk_seasons_number CHECK (season_number >= 1),
    title         VARCHAR(200),
    release_year  INT          CONSTRAINT chk_seasons_release_year CHECK (release_year BETWEEN 1900 AND 2100),
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_seasons_film_number UNIQUE (film_id, season_number)
);

CREATE TRIGGER trg_seasons_updated_at
    BEFORE UPDATE ON seasons
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_seasons_film_id ON seasons (film_id, season_number);

CREATE TABLE episodes (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    season_id        UUID         NOT NULL REFERENCES seasons(id) ON DELETE CASCADE,
    episode_number   INT          NOT NULL CONSTRAINT chk_episodes_number CHECK (episode_number >= 1),
    title            VARCHAR(200) NOT NULL,
    duration_minutes INT          CONSTRAINT chk_episodes_duration CHECK (duration_minutes > 0),
    air_date         DATE,
    status           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
                     CONSTRAINT chk_episodes_status CHECK (status IN ('DRAFT', 'PUBLISHED')),
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_episodes_season_number UNIQUE (season_id, episode_number)
);

CREATE TRIGGER trg_episodes_updated_at
    BEFORE UPDATE ON episodes
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_episodes_season_status ON episodes (season_id, status, episode_number);

CREATE TABLE streaming_sources (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    film_id        UUID          REFERENCES films(id) ON DELETE CASCADE,
    episode_id     UUID          REFERENCES episodes(id) ON DELETE CASCADE,
    audio_version  VARCHAR(20)   NOT NULL
                   CONSTRAINT chk_streaming_sources_audio CHECK (audio_version IN ('VIETSUB', 'THUYET_MINH', 'LONG_TIENG')),
    server_label   VARCHAR(100)  NOT NULL,
    stream_url     VARCHAR(2048) NOT NULL,
    quality_tier   VARCHAR(20),
    priority_order INT           NOT NULL DEFAULT 1 CONSTRAINT chk_streaming_sources_priority CHECK (priority_order >= 1),
    is_active      BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- Source must belong to either a single movie (film_id) OR a series episode (episode_id)
    CONSTRAINT chk_streaming_sources_owner CHECK (
        (film_id IS NOT NULL AND episode_id IS NULL) OR
        (film_id IS NULL AND episode_id IS NOT NULL)
    )
);

CREATE TRIGGER trg_streaming_sources_updated_at
    BEFORE UPDATE ON streaming_sources
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_streaming_sources_film_active    ON streaming_sources (film_id, is_active, priority_order) WHERE film_id IS NOT NULL;
CREATE INDEX idx_streaming_sources_episode_active ON streaming_sources (episode_id, is_active, priority_order) WHERE episode_id IS NOT NULL;

CREATE TABLE subtitles (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    film_id        UUID          REFERENCES films(id) ON DELETE CASCADE,
    episode_id     UUID          REFERENCES episodes(id) ON DELETE CASCADE,
    language_label VARCHAR(50)   NOT NULL,
    file_url       VARCHAR(2048) NOT NULL,
    format         VARCHAR(10)   NOT NULL
                   CONSTRAINT chk_subtitles_format CHECK (format IN ('VTT', 'SRT')),
    is_default     BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- Subtitle must belong to either a single movie (film_id) OR a series episode (episode_id)
    CONSTRAINT chk_subtitles_owner CHECK (
        (film_id IS NOT NULL AND episode_id IS NULL) OR
        (film_id IS NULL AND episode_id IS NOT NULL)
    )
);

CREATE TRIGGER trg_subtitles_updated_at
    BEFORE UPDATE ON subtitles
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_subtitles_film_id    ON subtitles (film_id) WHERE film_id IS NOT NULL;
CREATE INDEX idx_subtitles_episode_id ON subtitles (episode_id) WHERE episode_id IS NOT NULL;

-- ============================================================================
-- 3. TAXONOMY & MERCHANDISING (Section 4.2.3)
-- ============================================================================

CREATE TABLE genres (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(80)  NOT NULL UNIQUE,
    slug          VARCHAR(150) NOT NULL UNIQUE
                  CONSTRAINT chk_genres_slug CHECK (slug ~ '^[a-z0-9-]+$'),
    description   TEXT,
    display_order INT          NOT NULL DEFAULT 0,
    is_hidden     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_genres_updated_at
    BEFORE UPDATE ON genres
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE TABLE countries (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(80)  NOT NULL UNIQUE,
    slug          VARCHAR(150) NOT NULL UNIQUE
                  CONSTRAINT chk_countries_slug CHECK (slug ~ '^[a-z0-9-]+$'),
    description   TEXT,
    display_order INT          NOT NULL DEFAULT 0,
    is_hidden     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_countries_updated_at
    BEFORE UPDATE ON countries
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE TABLE topics (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(80)  NOT NULL UNIQUE,
    slug          VARCHAR(150) NOT NULL UNIQUE
                  CONSTRAINT chk_topics_slug CHECK (slug ~ '^[a-z0-9-]+$'),
    description   TEXT,
    display_order INT          NOT NULL DEFAULT 0,
    is_hidden     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_topics_updated_at
    BEFORE UPDATE ON topics
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

-- Join tables (ON DELETE RESTRICT on taxonomy side enforces BR-CM-05)
CREATE TABLE film_genres (
    film_id  UUID NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    genre_id UUID NOT NULL REFERENCES genres(id) ON DELETE RESTRICT,
    PRIMARY KEY (film_id, genre_id)
);

CREATE INDEX idx_film_genres_genre_id ON film_genres (genre_id);

CREATE TABLE film_countries (
    film_id    UUID NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    country_id UUID NOT NULL REFERENCES countries(id) ON DELETE RESTRICT,
    PRIMARY KEY (film_id, country_id)
);

CREATE INDEX idx_film_countries_country_id ON film_countries (country_id);

CREATE TABLE film_topics (
    film_id  UUID NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    topic_id UUID NOT NULL REFERENCES topics(id) ON DELETE RESTRICT,
    PRIMARY KEY (film_id, topic_id)
);

CREATE INDEX idx_film_topics_topic_id ON film_topics (topic_id);

CREATE TABLE people (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name     VARCHAR(120)  NOT NULL,
    original_name VARCHAR(120),
    role_type     VARCHAR(20)   NOT NULL
                  CONSTRAINT chk_people_role_type CHECK (role_type IN ('ACTOR', 'DIRECTOR', 'BOTH')),
    portrait_url  VARCHAR(2048),
    nationality   VARCHAR(80),
    birth_date    DATE,
    biography     TEXT,
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_people_updated_at
    BEFORE UPDATE ON people
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_people_full_name ON people (LOWER(full_name));

CREATE TABLE film_credits (
    film_id        UUID         NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    person_id      UUID         NOT NULL REFERENCES people(id) ON DELETE CASCADE,
    role           VARCHAR(20)  NOT NULL
                   CONSTRAINT chk_film_credits_role CHECK (role IN ('ACTOR', 'DIRECTOR')),
    character_name VARCHAR(120),
    billing_order  INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (film_id, person_id, role)
);

CREATE INDEX idx_film_credits_person_id ON film_credits (person_id);

CREATE TABLE homepage_banners (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    film_id          UUID          NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    tagline          VARCHAR(255),
    banner_image_url VARCHAR(2048) NOT NULL,
    display_order    INT           NOT NULL DEFAULT 0,
    start_at         TIMESTAMP,
    end_at           TIMESTAMP,
    is_active        BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_homepage_banners_updated_at
    BEFORE UPDATE ON homepage_banners
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_homepage_banners_active_order ON homepage_banners (is_active, display_order);

-- ============================================================================
-- 4. CUSTOMER ENGAGEMENT (Section 4.2.4)
-- ============================================================================

CREATE TABLE favorites (
    user_id    UUID      NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    film_id    UUID      NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, film_id)
);

CREATE INDEX idx_favorites_user_created ON favorites (user_id, created_at DESC);
CREATE INDEX idx_favorites_film_id      ON favorites (film_id);

CREATE TABLE watchlists (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    name       VARCHAR(60) NOT NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_watchlists_user_name UNIQUE (user_id, name)
);

CREATE TRIGGER trg_watchlists_updated_at
    BEFORE UPDATE ON watchlists
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_watchlists_user_created ON watchlists (user_id, created_at DESC);

CREATE TABLE watchlist_items (
    watchlist_id UUID      NOT NULL REFERENCES watchlists(id) ON DELETE CASCADE,
    film_id      UUID      NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    added_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (watchlist_id, film_id)
);

CREATE INDEX idx_watchlist_items_film_id ON watchlist_items (film_id);

CREATE TABLE watch_history (
    id                     UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                UUID          NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    film_id                UUID          NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    episode_id             UUID          REFERENCES episodes(id) ON DELETE SET NULL,
    last_timestamp_seconds INT           NOT NULL DEFAULT 0
                           CONSTRAINT chk_watch_history_timestamp CHECK (last_timestamp_seconds >= 0),
    progress_percent       NUMERIC(5, 2) NOT NULL DEFAULT 0.00
                           CONSTRAINT chk_watch_history_progress CHECK (progress_percent BETWEEN 0.00 AND 100.00),
    last_watched_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at             TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_watch_history_user_film UNIQUE (user_id, film_id)
);

CREATE TRIGGER trg_watch_history_updated_at
    BEFORE UPDATE ON watch_history
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_watch_history_user_recent ON watch_history (user_id, last_watched_at DESC);

CREATE TABLE comments (
    id                UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID          NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    film_id           UUID          NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    parent_comment_id UUID          REFERENCES comments(id) ON DELETE CASCADE,
    content           VARCHAR(1000) NOT NULL,
    has_spoiler       BOOLEAN       NOT NULL DEFAULT FALSE,
    status            VARCHAR(20)   NOT NULL DEFAULT 'PUBLISHED'
                      CONSTRAINT chk_comments_status CHECK (status IN ('PUBLISHED', 'FLAGGED', 'HIDDEN', 'DELETED')),
    created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_comments_updated_at
    BEFORE UPDATE ON comments
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_comments_film_root   ON comments (film_id, status, created_at DESC) WHERE parent_comment_id IS NULL;
CREATE INDEX idx_comments_parent_id   ON comments (parent_comment_id, created_at ASC) WHERE parent_comment_id IS NOT NULL;
CREATE INDEX idx_comments_moderation  ON comments (status, created_at DESC);

CREATE TABLE ratings (
    id          UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID          NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    film_id     UUID          NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    score       INT           NOT NULL CONSTRAINT chk_ratings_score CHECK (score BETWEEN 1 AND 10),
    review_text VARCHAR(1000),
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_ratings_user_film UNIQUE (user_id, film_id)
);

CREATE TRIGGER trg_ratings_updated_at
    BEFORE UPDATE ON ratings
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_ratings_film_id ON ratings (film_id);

-- ============================================================================
-- 5. OPERATIONS & GOVERNANCE (Section 4.2.5)
-- ============================================================================

CREATE TABLE issue_reports (
    id                   UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_user_id     UUID          REFERENCES user_profiles(id) ON DELETE SET NULL,
    film_id              UUID          NOT NULL REFERENCES films(id) ON DELETE CASCADE,
    episode_id           UUID          REFERENCES episodes(id) ON DELETE SET NULL,
    streaming_source_id  UUID          REFERENCES streaming_sources(id) ON DELETE SET NULL,
    issue_category       VARCHAR(30)   NOT NULL
                         CONSTRAINT chk_issue_reports_category CHECK (
                             issue_category IN ('VIDEO_NOT_LOADING', 'SUBTITLE_ISSUE', 'WRONG_EPISODE', 'AUDIO_ISSUE', 'OTHER')
                         ),
    note                 VARCHAR(500),
    status               VARCHAR(20)   NOT NULL DEFAULT 'OPEN'
                         CONSTRAINT chk_issue_reports_status CHECK (
                             status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'REJECTED')
                         ),
    resolution_note      VARCHAR(1000),
    resolved_by_staff_id UUID          REFERENCES user_profiles(id) ON DELETE SET NULL,
    created_at           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at          TIMESTAMP
);

CREATE TRIGGER trg_issue_reports_updated_at
    BEFORE UPDATE ON issue_reports
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

CREATE INDEX idx_issue_reports_status_created ON issue_reports (status, created_at DESC);
CREATE INDEX idx_issue_reports_source_status  ON issue_reports (streaming_source_id, status) WHERE streaming_source_id IS NOT NULL;

CREATE TABLE audit_logs (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    staff_user_id    UUID          NOT NULL REFERENCES user_profiles(id) ON DELETE RESTRICT,
    action_type      VARCHAR(100)  NOT NULL,
    target_entity    VARCHAR(100)  NOT NULL,
    target_entity_id UUID          NOT NULL,
    reason           VARCHAR(1000) NOT NULL,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_logs_staff_created ON audit_logs (staff_user_id, created_at DESC);
CREATE INDEX idx_audit_logs_created_desc  ON audit_logs (created_at DESC);

CREATE TABLE system_settings (
    setting_key   VARCHAR(100) PRIMARY KEY,
    setting_value VARCHAR(500) NOT NULL,
    description   VARCHAR(500),
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TRIGGER trg_system_settings_updated_at
    BEFORE UPDATE ON system_settings
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

-- ============================================================================
-- 6. DEFAULT RUNTIME CONFIGURATION SEED DATA (Section 1.4 & BR-CE-03 / BR-CR-02)
-- ============================================================================

INSERT INTO system_settings (setting_key, setting_value, description) VALUES
    ('max_watchlists_per_customer',        '20',   'Maximum number of custom watchlists a Customer can create (BR-CE-03)'),
    ('comment_max_length',                 '1000', 'Maximum character length of a single comment or reply (BR-CR-02)'),
    ('comment_rate_limit_count',           '5',    'Max comments/replies allowed per Customer within the rate-limit window (BR-CR-02)'),
    ('comment_rate_limit_window_sec',      '60',   'Sliding window duration in seconds for CommentRateLimiter (BR-CR-02)'),
    ('default_page_size',                  '20',   'Default number of film cards per cursor-paginated catalog page (20 films/page)'),
    ('homepage_carousel_item_limit',       '12',   'Maximum number of titles displayed per homepage carousel (III.1.6)'),
    ('default_streaming_server_priority',  '1',    'Default failover priority order for newly added streaming servers (III.1.6, BR-CM-07)'),
    ('homepage_cache_ttl_sec',             '300',  'Redis TTL in seconds for cached /phimhay carousels, rankings, and taxonomies (SD-02.1)'),
    ('watch_history_sync_interval_sec',    '15',   'Minimum debounced interval in seconds between Watch History heartbeats (SD-03.2)'),
    ('max_subtitle_file_size_mb',          '5',    'Maximum upload size in MB for .vtt and .srt UTF-8 subtitle files (BR-CM-04)'),
    ('max_avatar_file_size_mb',            '5',    'Maximum upload size in MB for Customer and Staff profile avatars (UC-CUS-10)'),
    ('login_brute_force_max_failures',     '5',    'Max consecutive failed login attempts before Keycloak temporary lockout (BR-AA-09)'),
    ('login_brute_force_lockout_sec',      '900',  'Temporary lockout duration in seconds after brute-force trigger (BR-AA-09)'),
    ('rate_limit_public_rpm',              '120',  'Max requests per minute per IP on public catalog and detail endpoints (BR-AA-08)'),
    ('rate_limit_search_autocomplete_rpm', '60',   'Max search and instant autocomplete requests per minute per IP (BR-AA-08)'),
    ('rate_limit_auth_register_rph',       '5',    'Max account registration attempts per hour per IP (BR-AA-08)'),
    ('rate_limit_issue_report_rph',        '10',   'Max playback issue reports per hour per IP/user (BR-AA-08)'),
    ('rate_limit_customer_write_rpm',      '30',   'Max Customer write mutations per minute per user (BR-AA-08)'),
    ('rate_limit_upload_rph',              '10',   'Max avatar upload requests per hour per Customer (BR-AA-08)'),
    ('rate_limit_staff_rpm',               '300',  'Operational request ceiling per minute per Staff account (BR-AA-08)')
ON CONFLICT (setting_key) DO NOTHING;
