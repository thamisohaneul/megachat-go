-- MegaChat Go: Voice Messages columns for public.messages
-- Safe & idempotent: adds voice note columns and ensures required media columns exist.

ALTER TABLE public.messages
    ADD COLUMN IF NOT EXISTS voice_note_url TEXT,
    ADD COLUMN IF NOT EXISTS voice_note_duration INTEGER DEFAULT 0,
    ADD COLUMN IF NOT EXISTS voice_note_waveform TEXT DEFAULT '',
    ADD COLUMN IF NOT EXISTS media_type TEXT,
    ADD COLUMN IF NOT EXISTS media_url TEXT,
    ADD COLUMN IF NOT EXISTS media_urls TEXT[],
    ADD COLUMN IF NOT EXISTS media_types TEXT[],
    ADD COLUMN IF NOT EXISTS media_title TEXT,
    ADD COLUMN IF NOT EXISTS media_subtitle TEXT,
    ADD COLUMN IF NOT EXISTS cloudinary_id TEXT,
    ADD COLUMN IF NOT EXISTS duration INTEGER DEFAULT 0,
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

-- Optional helpful index for fetching voice messages in conversations
CREATE INDEX IF NOT EXISTS idx_messages_voice_notes_conversation
    ON public.messages (sender_id, receiver_id, created_at DESC)
    WHERE media_type = 'voice_note' OR voice_note_url IS NOT NULL;
