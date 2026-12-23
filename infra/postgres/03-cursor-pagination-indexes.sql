-- ============================================================================
-- MIGRATION 03: CURSOR-BASED (KEYSET) PAGINATION INDEXES & DEFAULTS
-- Target DBMS: PostgreSQL 15+ / 16+
-- Purpose    : Composite (sort_column DESC, id DESC) indexes eliminating SQL OFFSET
-- ============================================================================

-- 1. Films keyset indexes across all supported sort keys (updated, views, rating, year)
CREATE INDEX IF NOT EXISTS idx_films_keyset_updated
    ON films (updated_at DESC, id DESC)
    WHERE is_deleted = FALSE;

CREATE INDEX IF NOT EXISTS idx_films_keyset_public_updated
    ON films (updated_at DESC, id DESC)
    WHERE visibility = 'PUBLISHED' AND is_deleted = FALSE;

CREATE INDEX IF NOT EXISTS idx_films_keyset_public_views
    ON films (view_count DESC, id DESC)
    WHERE visibility = 'PUBLISHED' AND is_deleted = FALSE;

CREATE INDEX IF NOT EXISTS idx_films_keyset_public_rating
    ON films (average_rating DESC, id DESC)
    WHERE visibility = 'PUBLISHED' AND is_deleted = FALSE;

CREATE INDEX IF NOT EXISTS idx_films_keyset_public_year
    ON films (release_year DESC NULLS LAST, id DESC)
    WHERE visibility = 'PUBLISHED' AND is_deleted = FALSE;

-- 2. Customers / Users keyset index
CREATE INDEX IF NOT EXISTS idx_user_profiles_keyset_role_created
    ON user_profiles (role, created_at DESC, id DESC);

-- 3. Favorites & Watch History keyset indexes
CREATE INDEX IF NOT EXISTS idx_favorites_keyset_user_created
    ON favorites (user_id, created_at DESC, film_id DESC);

CREATE INDEX IF NOT EXISTS idx_watch_history_keyset_user_recent
    ON watch_history (user_id, last_watched_at DESC, id DESC);

-- 4. Comments & Moderation keyset indexes
CREATE INDEX IF NOT EXISTS idx_comments_keyset_film_root
    ON comments (film_id, created_at DESC, id DESC)
    WHERE parent_comment_id IS NULL;

CREATE INDEX IF NOT EXISTS idx_comments_keyset_moderation
    ON comments (created_at DESC, id DESC);

-- 5. Staff Operations (Issues, Audit Logs, People) keyset indexes
CREATE INDEX IF NOT EXISTS idx_issue_reports_keyset_created
    ON issue_reports (created_at DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_audit_logs_keyset_created
    ON audit_logs (created_at DESC, id DESC);

CREATE INDEX IF NOT EXISTS idx_people_keyset_created
    ON people (created_at DESC, id DESC);

-- 6. Standardize catalog page size to 20 films per page & normalize age ratings
UPDATE system_settings
SET setting_value = '20',
    description   = 'Default number of film cards per cursor-paginated catalog page (20 films/page)'
WHERE setting_key = 'default_page_size';

UPDATE films SET age_rating = 'Mọi độ tuổi' WHERE age_rating = 'P';
UPDATE films SET age_rating = '13+'         WHERE age_rating = 'T13';
UPDATE films SET age_rating = '16+'         WHERE age_rating = 'T16';
UPDATE films SET age_rating = '18+'         WHERE age_rating = 'T18';
