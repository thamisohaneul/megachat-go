-- ============================================================================
-- MEGACHAT GO - COMPLETE SUPABASE SQL SCHEMA
-- REFACTORED WAVE SYSTEM + SOCIAL FEATURES
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. PROFILES TABLE
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email TEXT,
    first_name TEXT DEFAULT '',
    last_name TEXT DEFAULT '',
    full_name TEXT DEFAULT '',
    username TEXT UNIQUE,
    avatar_url TEXT,
    dob DATE DEFAULT '2000-01-01',
    country TEXT DEFAULT 'Botswana',
    gender TEXT,
    public_key TEXT,
    is_verified BOOLEAN DEFAULT false,
    verified BOOLEAN DEFAULT false,
    likes_count INT DEFAULT 0,
    is_online BOOLEAN DEFAULT false,
    last_seen TIMESTAMPTZ DEFAULT NOW(),
    last_seen_text TEXT DEFAULT 'Offline',
    share_link_id UUID UNIQUE DEFAULT gen_random_uuid(),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 2. MESSAGES TABLE
CREATE TABLE IF NOT EXISTS public.messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sender_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    receiver_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    is_read BOOLEAN DEFAULT false,
    read_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ DEFAULT NOW(),
    is_encrypted BOOLEAN DEFAULT false,
    is_edited BOOLEAN DEFAULT false,
    is_deleted BOOLEAN DEFAULT false,
    media_type TEXT DEFAULT 'NONE',
    media_title TEXT DEFAULT '',
    media_subtitle TEXT DEFAULT '',
    media_url TEXT DEFAULT '',
    reply_to_id UUID,
    reply_to_sender TEXT,
    reply_to_preview TEXT,
    reaction_emoji TEXT DEFAULT '',
    share_link_id UUID UNIQUE DEFAULT gen_random_uuid(),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 3. STORIES TABLE
CREATE TABLE IF NOT EXISTS public.stories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.profiles(id) ON DELETE CASCADE,
    content TEXT,
    media_url TEXT,
    caption TEXT,
    share_link_id UUID UNIQUE DEFAULT gen_random_uuid(),
    expires_at TIMESTAMPTZ DEFAULT (NOW() + INTERVAL '24 hours'),
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 4. PROFILES_WAVES TABLE (MASTER WAVE/CHANNEL TABLE)
CREATE TABLE IF NOT EXISTS public.profiles_waves (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wave_id TEXT UNIQUE NOT NULL, -- Logical ID like 'chan_123'
    wave_name TEXT NOT NULL,
    wave_info TEXT,
    wave_category TEXT,
    wave_url TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    is_verified BOOLEAN DEFAULT false,
    is_public BOOLEAN DEFAULT true,
    share_link_id UUID UNIQUE DEFAULT gen_random_uuid(),
    share_link TEXT,
    subscribers_count INT DEFAULT 0,
    admin_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    admin_full_name TEXT,
    admin_username TEXT,
    admin_display_name TEXT,
    admin_avatar_url TEXT,
    admin_is_verified BOOLEAN DEFAULT false,
    original_wave_id TEXT,
    last_post_content TEXT,
    last_post_at TIMESTAMPTZ,
    last_post_by_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    posts_count INT DEFAULT 0
);

-- 5. WAVES TABLE (INDIVIDUAL BROADCASTS)
DROP TABLE IF EXISTS public.waves CASCADE;
CREATE TABLE public.waves (
    id TEXT PRIMARY KEY DEFAULT gen_random_uuid()::text,
    wave_id TEXT NOT NULL REFERENCES public.profiles_waves(wave_id) ON DELETE CASCADE,
    admin_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    content TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    delivered_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    share_link_id UUID UNIQUE DEFAULT gen_random_uuid(),
    media_url TEXT,
    media_type TEXT DEFAULT 'NONE',
    media_title TEXT,
    media_subtitle TEXT
);

-- 6. POSTS TABLE (GENERAL SOCIAL POSTS)
DROP TABLE IF EXISTS public.posts CASCADE;
CREATE TABLE public.posts (
    id TEXT PRIMARY KEY DEFAULT gen_random_uuid()::text,
    user_id UUID REFERENCES public.profiles(id) ON DELETE CASCADE,
    author_id UUID REFERENCES public.profiles(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    image_url TEXT,
    likes_count INT DEFAULT 0,
    comments_count INT DEFAULT 0,
    share_link_id UUID UNIQUE DEFAULT gen_random_uuid(),
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 7. COMMENTS TABLE
CREATE TABLE IF NOT EXISTS public.comments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    post_id TEXT NOT NULL, -- Can be wave post or social post
    user_id UUID REFERENCES public.profiles(id) ON DELETE CASCADE,
    text TEXT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 8. INDEXES
CREATE INDEX IF NOT EXISTS idx_waves_wave_id ON public.waves(wave_id);
CREATE INDEX IF NOT EXISTS idx_comments_post_id ON public.comments(post_id);
CREATE INDEX IF NOT EXISTS idx_profiles_waves_admin_id ON public.profiles_waves(admin_id);

-- 9. RLS & POLICIES
ALTER TABLE public.profiles_waves ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.waves ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.posts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.comments ENABLE ROW LEVEL SECURITY;

DO $$
DECLARE
    tbl text;
BEGIN
    FOR tbl IN 
        SELECT tablename FROM pg_tables 
        WHERE schemaname = 'public' 
        AND tablename IN ('profiles_waves', 'waves', 'posts', 'comments', 'profiles', 'messages', 'stories')
    LOOP
        EXECUTE format('DROP POLICY IF EXISTS allow_all_ops ON public.%I;', tbl);
        EXECUTE format('CREATE POLICY allow_all_ops ON public.%I FOR ALL USING (true) WITH CHECK (true);', tbl);
    END LOOP;
END $$;

-- 10. REALTIME
ALTER PUBLICATION supabase_realtime ADD TABLE public.profiles_waves;
ALTER PUBLICATION supabase_realtime ADD TABLE public.waves;
ALTER PUBLICATION supabase_realtime ADD TABLE public.posts;
ALTER PUBLICATION supabase_realtime ADD TABLE public.comments;
