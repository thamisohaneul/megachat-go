import { encryptMessage, decryptMessage, getPrivateKey } from './e2e';

export interface ChatMessage {
  id: string;
  sender_id: string;
  receiver_id: string;
  content: string;
  is_encrypted: boolean;
  is_edited?: boolean;
  is_deleted?: boolean;
  reaction_emoji?: string;
  reply_to_id?: string | null;
  reply_to_sender?: string | null;
  reply_to_preview?: string | null;
  is_forwarded?: boolean;
  media_type?: string;
  media_title?: string;
  media_subtitle?: string;
  media_url?: string;
  created_at: string;
  plainText?: string;
}

export const cleanReceiverName = (name: string): string => {
  return name.replace(/^@+/, '').trim();
};

export const findReceiverInSupabase = async (supabase: any, receiverName: string) => {
  const clean = cleanReceiverName(receiverName);
  if (!clean) return null;

  // 1. Try exact username match (e.g. mark_zuckerberg)
  const { data: byUsername } = await supabase
    .from('profiles')
    .select('id, username, display_name, full_name, public_key')
    .ilike('username', clean)
    .maybeSingle();

  if (byUsername) return byUsername;

  // 2. Try display_name / full_name contains (e.g. Mark Zuckerberg)
  const { data: byDisplayName } = await supabase
    .from('profiles')
    .select('id, username, display_name, full_name, public_key')
    .or(`display_name.ilike.%${clean}%,full_name.ilike.%${clean}%`)
    .limit(1);

  if (byDisplayName && byDisplayName.length > 0) return byDisplayName[0];

  // 3. Try username contains or replaced spaces with underscores
  const slug = clean.toLowerCase().replace(/\s+/g, '_');
  const { data: bySlug } = await supabase
    .from('profiles')
    .select('id, username, display_name, full_name, public_key')
    .or(`username.ilike.%${clean}%,username.ilike.%${slug}%`)
    .limit(1);

  if (bySlug && bySlug.length > 0) return bySlug[0];

  // 4. Try matching direct UUID if clean is an ID
  const { data: byId } = await supabase
    .from('profiles')
    .select('id, username, display_name, full_name, public_key')
    .eq('id', clean)
    .maybeSingle();

  return byId || null;
};

export const handleSend = async (
  supabase: any,
  text: string,
  receiverName: string,
  extraMetadata: Partial<ChatMessage> = {}
): Promise<{ success: boolean; data?: any; error?: string }> => {
  try {
    console.log("Trying to send to:", receiverName);

    const receiver = await findReceiverInSupabase(supabase, receiverName);
    console.log("Found receiver in DB:", receiver);

    if (!receiver) {
      const msg = `User not found in Supabase for "${receiverName}". In Supabase profiles, username must match @${cleanReceiverName(receiverName)}`;
      alert(msg);
      return { success: false, error: msg };
    }

    if (!receiver.public_key) {
      const receiverLabel = receiver.display_name || receiver.full_name || receiver.username;
      const msg = `Found ${receiverLabel} but public_key is NULL in Supabase. Tell them to log in to generate their keys.`;
      alert(msg);
      return { success: false, error: msg };
    }

    const myPrivate = getPrivateKey();
    console.log("My private exists?", !!myPrivate);

    if (!myPrivate) {
      const msg = "You have no private key saved! Log in again to generate and save keys on this device.";
      alert(msg);
      return { success: false, error: msg };
    }

    const encrypted = await encryptMessage(text, myPrivate, receiver.public_key);
    console.log("Encrypted success:", encrypted.slice(0, 20) + "...");

    const {
      data: { user },
      error: userError
    } = await supabase.auth.getUser();

    if (userError || !user) {
      const msg = "You must be logged in to send messages.";
      alert(msg);
      return { success: false, error: msg };
    }

    const messageId = `msg_${Date.now()}_${Math.floor(Math.random() * 1000)}`;
    const nowIso = new Date().toISOString();

    const insertPayload = {
      id: messageId,
      sender_id: user.id,
      receiver_id: receiver.id,
      content: encrypted,
      is_encrypted: true,
      is_edited: false,
      is_deleted: false,
      created_at: nowIso,
      ...extraMetadata
    };

    const { data, error: insertError } = await supabase
      .from('messages')
      .insert(insertPayload)
      .select()
      .single();

    if (insertError) {
      console.error("Insert error:", insertError);
      alert("Insert error: " + insertError.message);
      return { success: false, error: insertError.message };
    }

    console.log("Message saved to Supabase ✅", data);
    return { success: true, data: { ...data, plainText: text } };
  } catch (e: any) {
    console.error("Encryption/Send error:", e);
    alert("Encryption error: " + (e?.message || String(e)));
    return { success: false, error: e?.message || String(e) };
  }
};

export const loadConversationMessages = async (
  supabase: any,
  receiverName: string
): Promise<{ messages: ChatMessage[]; receiverProfile?: any; error?: string }> => {
  try {
    const receiver = await findReceiverInSupabase(supabase, receiverName);
    if (!receiver) {
      return { messages: [], error: `Receiver "${receiverName}" not found` };
    }

    const {
      data: { user }
    } = await supabase.auth.getUser();
    if (!user) {
      return { messages: [], error: 'Not authenticated' };
    }

    const myPrivate = getPrivateKey();
    const theirPublic = receiver.public_key;

    const { data: rawMessages, error } = await supabase
      .from('messages')
      .select('*')
      .or(
        `and(sender_id.eq.${user.id},receiver_id.eq.${receiver.id}),and(sender_id.eq.${receiver.id},receiver_id.eq.${user.id})`
      )
      .order('created_at', { ascending: true });

    if (error || !rawMessages) {
      return { messages: [], error: error?.message };
    }

    const decrypted = await Promise.all(
      rawMessages.map(async (m: ChatMessage) => {
        if (!m.is_encrypted || !myPrivate || !theirPublic) {
          return { ...m, plainText: m.content };
        }
        if (m.is_deleted) {
          return {
            ...m,
            plainText: m.sender_id === user.id ? '🚫 You deleted this message' : '🚫 This message was deleted'
          };
        }
        try {
          const plain = await decryptMessage(m.content, myPrivate, theirPublic);
          return { ...m, plainText: plain };
        } catch {
          return { ...m, plainText: '🔒 Encrypted message' };
        }
      })
    );

    return { messages: decrypted, receiverProfile: receiver };
  } catch (err: any) {
    return { messages: [], error: err?.message || String(err) };
  }
};
