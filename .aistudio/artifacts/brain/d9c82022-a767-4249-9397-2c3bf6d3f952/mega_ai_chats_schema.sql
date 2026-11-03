-- ====================================================================
-- SUPABASE MEGA_AI_CHATS TABLE SCHEMA
-- This table stores the interaction history between users and MegaAI Copilot.
-- ====================================================================

CREATE TABLE IF NOT EXISTS public.mega_ai_chats (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL,
    chat_id TEXT NOT NULL,
    message_text TEXT NOT NULL,
    sender_role TEXT NOT NULL, -- 'USER' or 'AI'
    model_badge TEXT DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 1. Enable Row Level Security (RLS)
ALTER TABLE public.mega_ai_chats ENABLE ROW LEVEL SECURITY;

-- 2. Create Security Policies
-- Users can only see and manage their own AI interactions
CREATE POLICY "Users can manage their own AI chats"
    ON public.mega_ai_chats FOR ALL
    USING (auth.uid()::text = user_id);

-- 3. Create Indexes for High Performance Queries
CREATE INDEX IF NOT EXISTS idx_mega_ai_chats_user_id ON public.mega_ai_chats(user_id);
CREATE INDEX IF NOT EXISTS idx_mega_ai_chats_chat_id ON public.mega_ai_chats(chat_id);
CREATE INDEX IF NOT EXISTS idx_mega_ai_chats_created_at ON public.mega_ai_chats(created_at DESC);

-- 4. Enable Supabase Realtime for the MegaAI Chats Table
ALTER PUBLICATION supabase_realtime ADD TABLE public.mega_ai_chats;
