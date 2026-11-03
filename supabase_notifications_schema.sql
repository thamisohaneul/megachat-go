-- ====================================================================
-- SUPABASE NOTIFICATIONS TABLE SCHEMA
-- Creates the notifications table supporting all application notification triggers:
-- mentions (all waves, stories, comments), waves (posts, polls, mentions), 
-- stories (new stories), comments (post comments), and posts (new posts).
-- ====================================================================

-- 1. Create type enum if not exists
DO $$ BEGIN
    CREATE TYPE notification_category AS ENUM ('MENTION', 'WAVE', 'STORY', 'COMMENT', 'POST', 'NEW_MESSAGE');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 2. Create notifications table
CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL,
    recipient_handle TEXT DEFAULT '',
    sender_id TEXT DEFAULT '',
    sender_handle TEXT DEFAULT '',
    sender_name TEXT DEFAULT '',
    sender_avatar TEXT DEFAULT '',
    type TEXT NOT NULL DEFAULT 'MENTION', -- 'MENTION', 'WAVE', 'STORY', 'COMMENT', 'POST'
    title TEXT NOT NULL DEFAULT '',
    body TEXT NOT NULL DEFAULT '',
    
    -- Notification Category Detail Payloads
    mentions JSONB DEFAULT '[]'::jsonb, -- All wave, story, and comment @mentions payload
    waves JSONB DEFAULT '{}'::jsonb,    -- For new wave posts, polls, and wave mentions
    stories JSONB DEFAULT '{}'::jsonb,  -- For new stories and story reactions
    comments JSONB DEFAULT '{}'::jsonb, -- For post comments and replies
    posts JSONB DEFAULT '{}'::jsonb,    -- For new feed posts
    
    target_id TEXT DEFAULT '',
    link_url TEXT DEFAULT '',
    is_read BOOLEAN DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 3. Create Indexes for High Performance Queries
CREATE INDEX IF NOT EXISTS idx_notifications_user_id ON public.notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_notifications_recipient_handle ON public.notifications(recipient_handle);
CREATE INDEX IF NOT EXISTS idx_notifications_type ON public.notifications(type);
CREATE INDEX IF NOT EXISTS idx_notifications_created_at ON public.notifications(created_at DESC);

-- 4. Enable Row Level Security (RLS)
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;

-- 5. Create Security Rules
CREATE POLICY "Allow users to read own notifications"
    ON public.notifications FOR SELECT
    USING (auth.uid()::text = user_id OR recipient_handle = (SELECT username FROM public.profiles WHERE id = auth.uid()));

CREATE POLICY "Allow users to insert notifications"
    ON public.notifications FOR INSERT
    WITH CHECK (true);

CREATE POLICY "Allow users to update own notifications"
    ON public.notifications FOR UPDATE
    USING (auth.uid()::text = user_id OR recipient_handle = (SELECT username FROM public.profiles WHERE id = auth.uid()));

CREATE POLICY "Allow users to delete own notifications"
    ON public.notifications FOR DELETE
    USING (auth.uid()::text = user_id OR recipient_handle = (SELECT username FROM public.profiles WHERE id = auth.uid()));

-- 6. Enable Supabase Realtime for Notifications Table
ALTER PUBLICATION supabase_realtime ADD TABLE public.notifications;
