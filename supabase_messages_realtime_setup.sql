-- ==============================================================================
-- MegaChat Go: Supabase Realtime Messages, Reactions, Edits, Deletes & Typing Setup
-- Run this in your Supabase Dashboard -> SQL Editor -> Run
-- ==============================================================================

-- 1. Create or Upgrade the 'messages' Table and 'profiles' Table
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS is_online BOOLEAN DEFAULT FALSE;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS last_seen TIMESTAMPTZ DEFAULT NOW();
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS last_seen_text TEXT DEFAULT 'Offline';
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS public_key_version INT DEFAULT 1;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS public_key_changed_at TIMESTAMPTZ;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS is_verified BOOLEAN DEFAULT FALSE;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS verified_at TIMESTAMPTZ;

ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS message_type TEXT DEFAULT 'user';

CREATE INDEX IF NOT EXISTS idx_profiles_verified ON public.profiles(is_verified) WHERE is_verified = TRUE;

CREATE TABLE IF NOT EXISTS public.messages (
    id TEXT PRIMARY KEY,
    sender_id TEXT NOT NULL,
    receiver_id TEXT NOT NULL,
    content TEXT DEFAULT '',
    is_encrypted BOOLEAN DEFAULT false,
    is_edited BOOLEAN DEFAULT false,
    is_deleted BOOLEAN DEFAULT false,
    reaction_emoji TEXT DEFAULT '',
    reply_to_id TEXT,
    reply_to_sender TEXT,
    reply_to_preview TEXT,
    is_forwarded BOOLEAN DEFAULT false,
    media_type TEXT DEFAULT 'NONE',
    media_title TEXT DEFAULT '',
    media_subtitle TEXT DEFAULT '',
    media_url TEXT DEFAULT '',
    created_at TIMESTAMPTZ DEFAULT timezone('utc'::text, now()) NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT timezone('utc'::text, now()) NOT NULL
);

-- Safely add any missing columns if the table already exists
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS content TEXT DEFAULT '';
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS is_encrypted BOOLEAN DEFAULT false;
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS is_edited BOOLEAN DEFAULT false;
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS is_deleted BOOLEAN DEFAULT false;
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS reaction_emoji TEXT DEFAULT '';
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS reply_to_id TEXT;
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS reply_to_sender TEXT;
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS reply_to_preview TEXT;
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS is_forwarded BOOLEAN DEFAULT false;
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS media_type TEXT DEFAULT 'NONE';
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS media_title TEXT DEFAULT '';
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS media_subtitle TEXT DEFAULT '';
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS media_url TEXT DEFAULT '';
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ DEFAULT timezone('utc'::text, now());
ALTER TABLE public.messages ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ DEFAULT timezone('utc'::text, now());

-- 2. Create the 'typing_status' Table for Real-time Typing Indicators
CREATE TABLE IF NOT EXISTS public.typing_status (
    chat_id TEXT NOT NULL,
    user_id TEXT NOT NULL,
    is_typing BOOLEAN DEFAULT false NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT timezone('utc'::text, now()) NOT NULL,
    PRIMARY KEY (chat_id, user_id)
);

-- 3. High Performance Indexes for Lightning Fast Chat Queries
CREATE INDEX IF NOT EXISTS idx_messages_sender_receiver ON public.messages(sender_id, receiver_id);
CREATE INDEX IF NOT EXISTS idx_messages_created_at ON public.messages(created_at ASC);
CREATE INDEX IF NOT EXISTS idx_typing_status_chat_id ON public.typing_status(chat_id);

-- 4. Automatic 'updated_at' Trigger Function
CREATE OR REPLACE FUNCTION public.handle_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = timezone('utc'::text, now());
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS set_messages_updated_at ON public.messages;
CREATE TRIGGER set_messages_updated_at
    BEFORE UPDATE ON public.messages
    FOR EACH ROW
    EXECUTE FUNCTION public.handle_updated_at();

DROP TRIGGER IF EXISTS set_typing_updated_at ON public.typing_status;
CREATE TRIGGER set_typing_updated_at
    BEFORE UPDATE ON public.typing_status
    FOR EACH ROW
    EXECUTE FUNCTION public.handle_updated_at();

-- 5. Row Level Security (RLS) Configuration
ALTER TABLE public.messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.typing_status ENABLE ROW LEVEL SECURITY;

-- Allow users and anon clients (authenticated via JWT or Anon key) to read, insert, update
DROP POLICY IF EXISTS "Allow read messages" ON public.messages;
CREATE POLICY "Allow read messages" ON public.messages
    FOR SELECT USING (true);

DROP POLICY IF EXISTS "Allow insert messages" ON public.messages;
CREATE POLICY "Allow insert messages" ON public.messages
    FOR INSERT WITH CHECK (true);

DROP POLICY IF EXISTS "Allow update messages" ON public.messages;
CREATE POLICY "Allow update messages" ON public.messages
    FOR UPDATE USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Allow delete messages" ON public.messages;
CREATE POLICY "Allow delete messages" ON public.messages
    FOR DELETE USING (true);

DROP POLICY IF EXISTS "Allow all typing_status" ON public.typing_status;
CREATE POLICY "Allow all typing_status" ON public.typing_status
    FOR ALL USING (true) WITH CHECK (true);

GRANT SELECT, INSERT, UPDATE, DELETE ON public.typing_status TO anon, authenticated, service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.messages TO anon, authenticated, service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.profiles TO anon, authenticated, service_role;

-- 6. Enable Realtime Publications for Messages & Typing Indicators
DO $$
BEGIN
    -- Enable replication on messages
    ALTER TABLE public.messages REPLICA IDENTITY FULL;
    ALTER TABLE public.typing_status REPLICA IDENTITY FULL;

    -- Add to supabase_realtime publication if not already added
    BEGIN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.messages;
    EXCEPTION WHEN duplicate_object THEN
        NULL;
    END;

    BEGIN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.typing_status;
    EXCEPTION WHEN duplicate_object THEN
        NULL;
    END;
END $$;

-- 7. Ensure test policies are active
DROP POLICY IF EXISTS "Allow all insert for testing" ON public.messages;
CREATE POLICY "Allow all insert for testing" ON public.messages FOR INSERT WITH CHECK (true);

DROP POLICY IF EXISTS "Allow all select for testing" ON public.messages FOR SELECT USING (true);

-- 8. Clean up any old unencrypted / plaintext test messages
DELETE FROM public.messages WHERE is_encrypted = false OR content NOT LIKE '___%';
