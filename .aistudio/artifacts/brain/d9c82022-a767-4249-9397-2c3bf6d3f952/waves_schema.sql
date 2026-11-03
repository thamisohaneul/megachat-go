-- Delete existing waves table if any
DROP TABLE IF EXISTS waves;

-- Create the new waves table with the requested schema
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

-- Index for faster lookups by wave_id
CREATE INDEX idx_waves_wave_id ON waves(wave_id);

-- Enable Row Level Security (RLS)
ALTER TABLE waves ENABLE ROW LEVEL SECURITY;

-- Policy: Everyone can read wave posts
CREATE POLICY "Everyone can read wave posts" ON waves
    FOR SELECT USING (true);

-- Policy: Only wave admins can insert posts
-- (Assuming profiles_waves has an admin_id column)
CREATE POLICY "Admins can insert posts" ON waves
    FOR INSERT WITH CHECK (
        EXISTS (
            SELECT 1 FROM profiles_waves
            WHERE profiles_waves.wave_id = waves.wave_id
            AND profiles_waves.admin_id = auth.uid()
        )
    );

-- Policy: Only wave admins can update their posts
CREATE POLICY "Admins can update posts" ON waves
    FOR UPDATE USING (
        EXISTS (
            SELECT 1 FROM profiles_waves
            WHERE profiles_waves.wave_id = waves.wave_id
            AND profiles_waves.admin_id = auth.uid()
        )
    );

-- Policy: Only wave admins can delete their posts
CREATE POLICY "Admins can delete posts" ON waves
    FOR DELETE USING (
        EXISTS (
            SELECT 1 FROM profiles_waves
            WHERE profiles_waves.wave_id = waves.wave_id
            AND profiles_waves.admin_id = auth.uid()
        )
    );
