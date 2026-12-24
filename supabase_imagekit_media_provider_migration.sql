-- Idempotent migration: add ImageKit / multi-provider media tracking columns
-- beside existing Cloudinary columns. SAFE TO RUN MULTIPLE TIMES.
-- Does NOT drop, rename, or modify any existing cloudinary_id / cloudinary_public_id
-- columns or existing Cloudinary URLs.

-- Optional audit query (run separately in Supabase SQL Editor to verify no other tables):
-- SELECT table_name, column_name, data_type
-- FROM information_schema.columns
-- WHERE table_schema = 'public'
--   AND (column_name ILIKE '%cloudinary%')
-- ORDER BY table_name, column_name;

BEGIN;

-- 1. public.messages (currently has cloudinary_id, cloudinary_ids)
ALTER TABLE public.messages
  ADD COLUMN IF NOT EXISTS media_provider text DEFAULT 'cloudinary',
  ADD COLUMN IF NOT EXISTS provider_file_id text,
  ADD COLUMN IF NOT EXISTS provider_file_ids text[] DEFAULT '{}'::text[];

CREATE INDEX IF NOT EXISTS idx_messages_provider_file_id
  ON public.messages (provider_file_id)
  WHERE provider_file_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_messages_provider_file_ids
  ON public.messages USING GIN (provider_file_ids);

-- 2. public.posts (currently has cloudinary_id, cloudinary_ids)
ALTER TABLE public.posts
  ADD COLUMN IF NOT EXISTS media_provider text DEFAULT 'cloudinary',
  ADD COLUMN IF NOT EXISTS provider_file_id text,
  ADD COLUMN IF NOT EXISTS provider_file_ids text[] DEFAULT '{}'::text[];

CREATE INDEX IF NOT EXISTS idx_posts_provider_file_id
  ON public.posts (provider_file_id)
  WHERE provider_file_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_posts_provider_file_ids
  ON public.posts USING GIN (provider_file_ids);

-- 3. public.waves (currently has cloudinary_public_id, cloudinary_public_ids)
ALTER TABLE public.waves
  ADD COLUMN IF NOT EXISTS media_provider text DEFAULT 'cloudinary',
  ADD COLUMN IF NOT EXISTS provider_file_id text,
  ADD COLUMN IF NOT EXISTS provider_file_ids text[] DEFAULT '{}'::text[];

CREATE INDEX IF NOT EXISTS idx_waves_provider_file_id
  ON public.waves (provider_file_id)
  WHERE provider_file_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_waves_provider_file_ids
  ON public.waves USING GIN (provider_file_ids);

-- 4. public.official_announcements (currently has cloudinary_public_id)
ALTER TABLE public.official_announcements
  ADD COLUMN IF NOT EXISTS media_provider text DEFAULT 'cloudinary',
  ADD COLUMN IF NOT EXISTS provider_file_id text;

CREATE INDEX IF NOT EXISTS idx_official_announcements_provider_file_id
  ON public.official_announcements (provider_file_id)
  WHERE provider_file_id IS NOT NULL;

COMMIT;
