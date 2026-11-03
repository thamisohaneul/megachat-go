-- 1. Ensure profiles_waves table has all requested columns
CREATE TABLE IF NOT EXISTS profiles_waves (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wave_id UUID UNIQUE DEFAULT gen_random_uuid(),
    wave_name TEXT NOT NULL,
    wave_info TEXT,
    wave_category TEXT DEFAULT 'General',
    wave_url TEXT,
    wave_description TEXT,
    created_at TIMESTAMPTZ DEFAULT now(),
    updated_at TIMESTAMPTZ DEFAULT now(),
    is_verified BOOLEAN DEFAULT false,
    is_public BOOLEAN DEFAULT true,
    share_link_id TEXT,
    share_link TEXT,
    subscribers_count INTEGER DEFAULT 0,
    admin_id UUID REFERENCES profiles(id),
    admin_full_name TEXT,
    admin_username TEXT,
    admin_display_name TEXT,
    admin_avatar_url TEXT,
    admin_is_verified BOOLEAN DEFAULT false,
    original_wave_id UUID,
    last_post_content TEXT,
    last_post_at TIMESTAMPTZ,
    last_post_by_id UUID REFERENCES profiles(id),
    posts_count INTEGER DEFAULT 0
);

-- 2. Drop and recreate waves table (posts in waves)
DROP TABLE IF EXISTS waves;
CREATE TABLE waves (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wave_id UUID NOT NULL REFERENCES profiles_waves(wave_id) ON DELETE CASCADE,
    admin_id UUID NOT NULL REFERENCES profiles(id),
    content TEXT,
    created_at TIMESTAMPTZ DEFAULT now(),
    delivered_at TIMESTAMPTZ DEFAULT now(),
    updated_at TIMESTAMPTZ DEFAULT now(),
    share_link_id TEXT,
    media_url TEXT,
    media_type TEXT DEFAULT 'NONE',
    media_title TEXT,
    media_subtitle TEXT
);

-- Index for faster lookups
CREATE INDEX IF NOT EXISTS idx_waves_wave_id ON waves(wave_id);
CREATE INDEX IF NOT EXISTS idx_profiles_waves_admin_id ON profiles_waves(admin_id);

-- Enable RLS
ALTER TABLE profiles_waves ENABLE ROW LEVEL SECURITY;
ALTER TABLE waves ENABLE ROW LEVEL SECURITY;

-- Policies for profiles_waves
CREATE POLICY "Public profiles_waves are viewable by everyone" ON profiles_waves
    FOR SELECT USING (true);

CREATE POLICY "Users can create their own waves" ON profiles_waves
    FOR INSERT WITH CHECK (auth.uid() = admin_id);

CREATE POLICY "Users can update their own waves" ON profiles_waves
    FOR UPDATE USING (auth.uid() = admin_id);

-- Policies for waves
CREATE POLICY "Everyone can read wave posts" ON waves
    FOR SELECT USING (true);

CREATE POLICY "Admins can insert posts" ON waves
    FOR INSERT WITH CHECK (
        EXISTS (
            SELECT 1 FROM profiles_waves
            WHERE profiles_waves.wave_id = waves.wave_id
            AND profiles_waves.admin_id = auth.uid()
        )
    );

CREATE POLICY "Admins can update posts" ON waves
    FOR UPDATE USING (
        EXISTS (
            SELECT 1 FROM profiles_waves
            WHERE profiles_waves.wave_id = waves.wave_id
            AND profiles_waves.admin_id = auth.uid()
        )
    );

CREATE POLICY "Admins can delete posts" ON waves
    FOR DELETE USING (
        EXISTS (
            SELECT 1 FROM profiles_waves
            WHERE profiles_waves.wave_id = waves.wave_id
            AND profiles_waves.admin_id = auth.uid()
        )
    );
