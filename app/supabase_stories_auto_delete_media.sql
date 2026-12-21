-- ============================================================================
-- MEGACHAT GO - STORIES AUTO-DELETE MEDIA FROM 'stories' BUCKET
-- Keeps existing public.stories table + 'stories' storage bucket!
-- Automatically deletes bucket media when:
--   1) is_active changes to false (soft delete OR expiration cleanup)
--   2) A story row is hard-deleted (trigger: on_story_deleted_delete_media)
-- ============================================================================

-- 1. Ensure 'stories' bucket exists and is public
INSERT INTO storage.buckets (id, name, public)
VALUES ('stories', 'stories', true)
ON CONFLICT (id) DO UPDATE SET public = true;

-- 2. Ensure required columns exist on public.stories
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS is_active BOOLEAN DEFAULT true;
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS media_url TEXT;
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS media_urls TEXT[];
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS media_type TEXT;
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS media_count INT DEFAULT 0;
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS is_collage BOOLEAN DEFAULT false;
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS visibility TEXT DEFAULT 'Public';
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS view_count INT DEFAULT 0;
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS expires_at TIMESTAMPTZ DEFAULT (NOW() + INTERVAL '24 hours');
ALTER TABLE public.stories ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ DEFAULT NOW();

-- 3. Helper to extract the storage object path inside the 'stories' bucket
CREATE OR REPLACE FUNCTION public.extract_stories_bucket_path(raw_url TEXT)
RETURNS TEXT
LANGUAGE plpgsql
IMMUTABLE
AS $$
DECLARE
    cleaned TEXT;
    extracted TEXT;
BEGIN
    IF raw_url IS NULL OR btrim(raw_url) = '' THEN
        RETURN NULL;
    END IF;

    -- Strip query string parameters (?token=..., etc.)
    cleaned := split_part(btrim(raw_url), '?', 1);

    IF cleaned LIKE '%/storage/v1/object/public/stories/%' THEN
        extracted := split_part(cleaned, '/storage/v1/object/public/stories/', 2);
    ELSIF cleaned LIKE '%/storage/v1/object/sign/stories/%' THEN
        extracted := split_part(cleaned, '/storage/v1/object/sign/stories/', 2);
    ELSIF cleaned LIKE '%/storage/v1/object/authenticated/stories/%' THEN
        extracted := split_part(cleaned, '/storage/v1/object/authenticated/stories/', 2);
    ELSIF cleaned LIKE '%/storage/v1/object/stories/%' THEN
        extracted := split_part(cleaned, '/storage/v1/object/stories/', 2);
    ELSIF cleaned LIKE 'stories/%' THEN
        extracted := substring(cleaned FROM 9);
    ELSIF cleaned LIKE 'http://%' OR cleaned LIKE 'https://%' THEN
        IF position('/stories/' IN cleaned) > 0 THEN
            extracted := split_part(cleaned, '/stories/', 2);
        ELSE
            RETURN NULL;
        END IF;
    ELSE
        extracted := cleaned;
    END IF;

    extracted := replace(ltrim(extracted, '/'), '%20', ' ');
    IF extracted IS NULL OR btrim(extracted) = '' THEN
        RETURN NULL;
    END IF;
    RETURN extracted;
END;
$$;

-- 4. Trigger function: Delete all story media files (single photo, collage files, video)
--    from storage.objects in the 'stories' bucket
CREATE OR REPLACE FUNCTION public.delete_story_media_from_storage()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, storage
AS $$
DECLARE
    v_paths TEXT[];
BEGIN
    SELECT ARRAY(
        SELECT DISTINCT p
        FROM (
            SELECT public.extract_stories_bucket_path(OLD.media_url) AS p
            UNION ALL
            SELECT public.extract_stories_bucket_path(u) AS p
            FROM unnest(COALESCE(OLD.media_urls, ARRAY[]::TEXT[])) AS u
        ) sub
        WHERE p IS NOT NULL AND btrim(p) <> ''
    )
    INTO v_paths;

    IF v_paths IS NOT NULL AND array_length(v_paths, 1) > 0 THEN
        DELETE FROM storage.objects
        WHERE bucket_id = 'stories'
          AND name = ANY(v_paths);
    END IF;

    RETURN COALESCE(NEW, OLD);
END;
$$;

-- 5. Trigger on soft delete / expiration (is_active -> false)
DROP TRIGGER IF EXISTS on_story_deactivated_delete_media ON public.stories;
CREATE TRIGGER on_story_deactivated_delete_media
AFTER UPDATE OF is_active ON public.stories
FOR EACH ROW
WHEN (OLD.is_active IS DISTINCT FROM NEW.is_active AND NEW.is_active = false)
EXECUTE FUNCTION public.delete_story_media_from_storage();

-- 6. Trigger on hard delete (DELETE FROM public.stories)
DROP TRIGGER IF EXISTS on_story_deleted_delete_media ON public.stories;
CREATE TRIGGER on_story_deleted_delete_media
AFTER DELETE ON public.stories
FOR EACH ROW
EXECUTE FUNCTION public.delete_story_media_from_storage();

-- 7. Expired story cleanup function (sets is_active = false, triggering media cleanup)
CREATE OR REPLACE FUNCTION public.deactivate_expired_stories()
RETURNS INTEGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, storage
AS $$
DECLARE
    v_count INTEGER;
BEGIN
    UPDATE public.stories
    SET is_active = false
    WHERE is_active = true
      AND expires_at IS NOT NULL
      AND expires_at < NOW();

    GET DIAGNOSTICS v_count = ROW_COUNT;
    RETURN v_count;
END;
$$;

-- Schedule automatic expired story cleanup if pg_cron is enabled
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_extension WHERE extname = 'pg_cron') THEN
        PERFORM cron.unschedule('megachat_cleanup_expired_stories');
        PERFORM cron.schedule(
            'megachat_cleanup_expired_stories',
            '*/15 * * * *',
            'SELECT public.deactivate_expired_stories();'
        );
    END IF;
EXCEPTION WHEN OTHERS THEN
    NULL;
END $$;

-- 8. Ensure RLS policies on public.stories & storage.objects ('stories' bucket)
ALTER TABLE public.stories ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS stories_select_active ON public.stories;
CREATE POLICY stories_select_active
    ON public.stories
    FOR SELECT
    USING (is_active = true AND (expires_at IS NULL OR expires_at > NOW()));

DROP POLICY IF EXISTS stories_insert_own ON public.stories;
CREATE POLICY stories_insert_own
    ON public.stories
    FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS stories_update_own ON public.stories;
CREATE POLICY stories_update_own
    ON public.stories
    FOR UPDATE
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS stories_delete_own ON public.stories;
CREATE POLICY stories_delete_own
    ON public.stories
    FOR DELETE
    TO authenticated
    USING (auth.uid() = user_id);

DROP POLICY IF EXISTS stories_bucket_public_read ON storage.objects;
CREATE POLICY stories_bucket_public_read
    ON storage.objects
    FOR SELECT
    USING (bucket_id = 'stories');

DROP POLICY IF EXISTS stories_bucket_auth_upload ON storage.objects;
CREATE POLICY stories_bucket_auth_upload
    ON storage.objects
    FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'stories'
        AND (storage.foldername(name))[1] = auth.uid()::text
    );

DROP POLICY IF EXISTS stories_bucket_auth_update ON storage.objects;
CREATE POLICY stories_bucket_auth_update
    ON storage.objects
    FOR UPDATE
    TO authenticated
    USING (
        bucket_id = 'stories'
        AND (storage.foldername(name))[1] = auth.uid()::text
    );

DROP POLICY IF EXISTS stories_bucket_auth_delete ON storage.objects;
CREATE POLICY stories_bucket_auth_delete
    ON storage.objects
    FOR DELETE
    TO authenticated
    USING (
        bucket_id = 'stories'
        AND (storage.foldername(name))[1] = auth.uid()::text
    );
