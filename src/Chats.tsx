import React, { useState, useEffect } from 'react';
import { createClient } from '@supabase/supabase-js';
import { encryptMessage, decryptMessage, generateKeys, savePrivateKey, getPrivateKey } from './lib/e2e';

export const supabase = createClient(
  'https://oytqbkxndblzhouumiuo.supabase.co',
  process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY || 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.e30.dummy'
);

interface Profile {
  id: string;
  username: string;
  public_key?: string;
  full_name?: string;
  avatar_url?: string;
  is_online?: boolean;
  last_seen?: string;
  last_seen_text?: string;
  is_verified?: boolean;
}

interface Message {
  id: string;
  sender_id: string;
  receiver_id: string;
  content: string;
  is_encrypted: boolean;
  is_read?: boolean;
  created_at?: string;
  plain?: string;
  message_type?: string;
  media_type?: string;
  media_url?: string;
}

// 5. Verified Checkmark Badge Component
export function VerifiedBadge({ size = 16 }: { size?: number }) {
  return (
    <span
      className="inline-flex items-center justify-center bg-blue-500 rounded-full ml-1"
      style={{
        width: size,
        height: size,
        borderRadius: '50%',
        backgroundColor: '#3B82F6',
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
        marginLeft: 4,
        verticalAlign: 'middle'
      }}
    >
      <svg viewBox="0 0 24 24" fill="white" style={{ width: size * 0.7, height: size * 0.7 }}>
        <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z" />
      </svg>
    </span>
  );
}

// LinkifiedText Component
function LinkifiedText({ text, isOwn }: { text: string; isOwn: boolean }) {
  const urlRegex = /(https?:\/\/[^\s]+|www\.[^\s]+)/g;
  const parts = text.split(urlRegex);

  return (
    <>
      {parts.map((part, i) => {
        if (part.match(urlRegex)) {
          const href = part.startsWith('http') ? part : `https://${part}`;
          return (
            <a
              key={i}
              href={href}
              target="_blank"
              rel="noopener noreferrer"
              className="underline font-bold"
              style={{
                color: isOwn ? '#F5D0FF' : '#5B21B6',
                textDecoration: 'underline',
                fontWeight: 'bold'
              }}
              onClick={(e) => e.stopPropagation()}
            >
              {part}
            </a>
          );
        }
        return part;
      })}
    </>
  );
}

function saveUserKeys(userId: string, privateKey: string, publicKey: string) {
  localStorage.setItem(`megachat_private_key_${userId}`, privateKey);
  localStorage.setItem(`megachat_public_key_${userId}`, publicKey);
  localStorage.setItem('megachat_private_key', privateKey);
  localStorage.setItem('megachat_public_key', publicKey);
}

// 1. Force System Notification for All Events (Service Worker / Status Bar Badge)
export async function forceSystemNotification(title: string, body: string, url: string, senderId: string) {
  if (typeof window === 'undefined') return;

  if ('Notification' in window && Notification.permission !== 'granted') {
    await Notification.requestPermission();
  }

  if ('Notification' in window && Notification.permission === 'granted') {
    try {
      if ('serviceWorker' in navigator) {
        const registration = await navigator.serviceWorker.ready;
        await registration.showNotification(title, {
          body: body,
          icon: '/icons/icon-192.png',
          badge: '/icons/badge-bolt-72.png',
          vibrate: [200, 100, 200],
          tag: senderId || 'megachat',
          data: { url: url || '/' },
          requireInteraction: false
        });
      } else {
        new Notification(title, {
          body: body,
          icon: '/icons/icon-192.png'
        });
      }

      if ('setAppBadge' in navigator) {
        // @ts-ignore
        navigator.setAppBadge(1).catch(() => {});
      }
    } catch (e) {
      console.log("Notification note:", e);
    }
  }
}

export default function Chats() {
  const [selectedUser, setSelectedUser] = useState<Profile>({ id: '', username: 'mark_zuckerberg' });
  const [inputText, setInputText] = useState('');
  const [messages, setMessages] = useState<Message[]>([]);
  const [profiles, setProfiles] = useState<Profile[]>([]);
  const [currentUser, setCurrentUser] = useState<any>(null);
  const [activeTab, setActiveTab] = useState<'chats' | 'updates' | 'peeps' | 'profile'>('chats');
  const [refreshing, setRefreshing] = useState(false);
  const [hasPhotoPermission, setHasPhotoPermission] = useState(false);

  // WhatsApp-style Unread Notification State
  const [unreadCounts, setUnreadCounts] = useState<Record<string, number>>({});
  const [totalUnread, setTotalUnread] = useState(0);

  // Service Worker Registration & App Re-open logic
  useEffect(() => {
    if (typeof window !== 'undefined') {
      if ('serviceWorker' in navigator) {
        navigator.serviceWorker.register('/sw.js').then((reg) => {
          console.log("SW registered ✅", reg);
        }).catch((err) => {
          console.log("SW reg note:", err);
        });
      }

      // Check photo permission state
      setHasPhotoPermission(localStorage.getItem('photo_permission_granted') === 'true');

      // 3. When user closes app and opens again -> go to updates screen
      const wasClosed = sessionStorage.getItem('app_was_closed');
      if (!wasClosed) {
        sessionStorage.setItem('app_was_closed', 'true');
        setActiveTab('updates');
      }

      const handleBeforeUnload = () => {
        sessionStorage.removeItem('app_was_closed');
      };

      window.addEventListener('beforeunload', handleBeforeUnload);
      window.addEventListener('pagehide', handleBeforeUnload);

      const handleVisibilityChange = () => {
        if (!document.hidden && currentUser) {
          fetchMessages();
          loadProfiles();
        }
      };
      document.addEventListener('visibilitychange', handleVisibilityChange);

      return () => {
        window.removeEventListener('beforeunload', handleBeforeUnload);
        window.removeEventListener('pagehide', handleBeforeUnload);
        document.removeEventListener('visibilitychange', handleVisibilityChange);
      };
    }
  }, []);

  useEffect(() => {
    initAuth();
    loadProfiles();
  }, []);

  // Presence / Online Status Handler
  useEffect(() => {
    if (!currentUser?.id) return;

    const setOnline = async () => {
      await supabase.from('profiles').update({
        is_online: true,
        last_seen: new Date().toISOString(),
        last_seen_text: 'Online'
      }).eq('id', currentUser.id);
    };

    const setOffline = async () => {
      const now = new Date();
      const timeStr = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
      await supabase.from('profiles').update({
        is_online: false,
        last_seen: now.toISOString(),
        last_seen_text: `Recently left ${timeStr}`
      }).eq('id', currentUser.id);
    };

    setOnline();

    const interval = setInterval(setOnline, 60000);

    return () => {
      clearInterval(interval);
      setOffline();
    };
  }, [currentUser]);

  useEffect(() => {
    if (selectedUser?.username && currentUser) {
      fetchMessages();
      clearUnreadForUser(selectedUser.id);
    }
  }, [selectedUser, currentUser]);

  // Realtime System Notifications across all tables (messages, posts, likes, comments)
  useEffect(() => {
    if (!currentUser?.id) return;

    fetchInitialUnreadCount(currentUser.id);

    // 1. Messages Channel
    const msgChannel = supabase
      .channel(`unread-${currentUser.id}`)
      .on(
        'postgres_changes',
        {
          event: 'INSERT',
          schema: 'public',
          table: 'messages',
          filter: `receiver_id=eq.${currentUser.id}`
        },
        (payload) => {
          const newMsg = payload.new as Message;
          forceSystemNotification('MegaChat Go 💬', newMsg.plain || 'New encrypted message received!', `/chat/${newMsg.sender_id}`, newMsg.sender_id);

          setUnreadCounts((prev) => {
            const senderId = newMsg.sender_id;
            if (selectedUser?.id === senderId) return prev;

            const newCounts = { ...prev, [senderId]: (prev[senderId] || 0) + 1 };
            const total = Object.values(newCounts).reduce((a, b) => a + b, 0);
            setTotalUnread(total);

            if (typeof document !== 'undefined') {
              document.title = total > 0 ? `(${total}) MegaChat-Go` : 'MegaChat-Go';
            }

            return newCounts;
          });
        }
      )
      .subscribe();

    // 2. Posts Channel
    const postsChannel = supabase
      .channel('posts-notif')
      .on(
        'postgres_changes',
        { event: 'INSERT', schema: 'public', table: 'posts' },
        (payload: any) => {
          if (payload.new?.user_id !== currentUser.id) {
            forceSystemNotification(
              `${payload.new?.username || 'Peep'} posted`,
              payload.new?.caption || payload.new?.content || 'New post on MegaChat Go',
              `/post/${payload.new?.id}`,
              payload.new?.user_id
            );
          }
        }
      )
      .subscribe();

    // 3. Likes Channel
    const likesChannel = supabase
      .channel('likes-notif')
      .on(
        'postgres_changes',
        { event: 'INSERT', schema: 'public', table: 'likes', filter: `post_owner_id=eq.${currentUser.id}` },
        (payload: any) => {
          forceSystemNotification(
            'New Like ❤️',
            `${payload.new?.liker_name || 'Someone'} liked your story/post`,
            `/story/${payload.new?.post_id}`,
            payload.new?.liker_id
          );
        }
      )
      .subscribe();

    // 4. Comments Channel
    const commentsChannel = supabase
      .channel('comments-notif')
      .on(
        'postgres_changes',
        { event: 'INSERT', schema: 'public', table: 'comments', filter: `post_owner_id=eq.${currentUser.id}` },
        (payload: any) => {
          forceSystemNotification(
            'New Comment 💬',
            `${payload.new?.username || 'Someone'}: ${payload.new?.text || 'Commented on your post'}`,
            `/post/${payload.new?.post_id}`,
            payload.new?.user_id
          );
        }
      )
      .subscribe();

    return () => {
      supabase.removeChannel(msgChannel);
      supabase.removeChannel(postsChannel);
      supabase.removeChannel(likesChannel);
      supabase.removeChannel(commentsChannel);
    };
  }, [currentUser, selectedUser]);

  const initAuth = async () => {
    const { data: { user } } = await supabase.auth.getUser();
    if (user) {
      setCurrentUser(user);
      const userId = user.id;

      let privateKey = localStorage.getItem(`megachat_private_key_${userId}`);
      let publicKey = localStorage.getItem(`megachat_public_key_${userId}`);

      if (!privateKey || !publicKey) {
        const { data: prof } = await supabase.from('profiles').select('public_key').eq('id', userId).maybeSingle();
        if (prof?.public_key) {
          const keys = await generateKeys();
          privateKey = keys.privateKeyString;
          publicKey = keys.publicKeyString;
          saveUserKeys(userId, privateKey, publicKey);
          await supabase.from('profiles').update({ public_key: publicKey }).eq('id', userId);
        } else {
          const keys = await generateKeys();
          privateKey = keys.privateKeyString;
          publicKey = keys.publicKeyString;
          saveUserKeys(userId, privateKey, publicKey);
          await supabase.from('profiles').update({ public_key: publicKey }).eq('id', userId);
        }
      } else {
        localStorage.setItem('megachat_private_key', privateKey);
        localStorage.setItem('megachat_public_key', publicKey);
      }
    }
  };

  const loadProfiles = async () => {
    const { data: { user } } = await supabase.auth.getUser();
    const { data } = await supabase.from('profiles').select('id, username, public_key, full_name, is_online, last_seen, last_seen_text, is_verified').limit(50);
    if (data) {
      const filtered = user ? data.filter((p) => p.id !== user.id) : data;
      setProfiles(filtered);
    }
  };

  const fetchInitialUnreadCount = async (userId: string) => {
    try {
      const { data } = await supabase
        .from('messages')
        .select('sender_id')
        .eq('receiver_id', userId)
        .eq('is_read', false);

      if (data) {
        const counts: Record<string, number> = {};
        data.forEach((m) => {
          counts[m.sender_id] = (counts[m.sender_id] || 0) + 1;
        });
        setUnreadCounts(counts);
        const total = Object.values(counts).reduce((a, b) => a + b, 0);
        setTotalUnread(total);
        if (typeof document !== 'undefined') {
          document.title = total > 0 ? `(${total}) MegaChat-Go` : 'MegaChat-Go';
        }
      }
    } catch {
      // is_read optional
    }
  };

  const clearUnreadForUser = async (userId: string) => {
    if (!userId) return;

    setUnreadCounts((prev) => {
      const newCounts = { ...prev };
      delete newCounts[userId];
      const total = Object.values(newCounts).reduce((a, b) => a + b, 0);
      setTotalUnread(total);
      if (typeof document !== 'undefined') {
        document.title = total > 0 ? `(${total}) MegaChat-Go` : 'MegaChat-Go';
      }
      return newCounts;
    });

    if (currentUser?.id) {
      try {
        await supabase
          .from('messages')
          .update({ is_read: true })
          .eq('receiver_id', currentUser.id)
          .eq('sender_id', userId);
      } catch {
        // Option
      }
    }
  };

  const fetchMessages = async () => {
    const clean = selectedUser.username.replace('@', '').trim();
    const { data: receiver } = await supabase
      .from('profiles')
      .select('id, public_key, is_online, last_seen, last_seen_text, is_verified')
      .ilike('username', clean)
      .maybeSingle();

    if (!receiver) return;
    if (receiver.id && receiver.id !== selectedUser.id) {
      setSelectedUser((prev) => ({
        ...prev,
        id: receiver.id,
        is_online: receiver.is_online,
        last_seen: receiver.last_seen,
        last_seen_text: receiver.last_seen_text,
        is_verified: receiver.is_verified
      }));
    }

    const { data: { user } } = await supabase.auth.getUser();
    if (!user) return;

    // 2. Encryption Keys Changed Banner check
    if (receiver.id && receiver.public_key) {
      const lastKnownKey = localStorage.getItem(`known_public_key_${receiver.id}`);
      const currentKey = receiver.public_key;

      if (lastKnownKey && lastKnownKey !== currentKey) {
        const bannerNotice: Message = {
          id: `sys_key_${Date.now()}`,
          sender_id: 'system',
          receiver_id: user.id,
          content: 'Encryption keys 🔑 have been changed in this chat',
          is_encrypted: false,
          plain: 'Encryption keys 🔑 have been changed in this chat',
          message_type: 'system'
        };

        await supabase.from('messages').insert({
          sender_id: user.id,
          receiver_id: receiver.id,
          content: 'Encryption keys 🔑 have been changed in this chat',
          message_type: 'system',
          is_encrypted: false
        });

        localStorage.setItem(`known_public_key_${receiver.id}`, currentKey);
      } else if (!lastKnownKey) {
        localStorage.setItem(`known_public_key_${receiver.id}`, currentKey);
      }
    }

    const myPriv = localStorage.getItem('megachat_private_key');
    const { data: msgs } = await supabase
      .from('messages')
      .select('*')
      .or(`and(sender_id.eq.${user.id},receiver_id.eq.${receiver.id}),and(sender_id.eq.${receiver.id},receiver_id.eq.${user.id})`)
      .order('created_at', { ascending: true });

    if (msgs) {
      const decrypted = await Promise.all(
        msgs.map(async (m) => {
          if (m.message_type === 'system') {
            return { ...m, plain: m.content };
          }
          if (!m.is_encrypted || !myPriv || !receiver.public_key) {
            return { ...m, plain: m.content };
          }
          const text = await decryptMessage(m.content, myPriv, receiver.public_key);
          return { ...m, plain: text };
        })
      );
      setMessages(decrypted);
    }
  };

  const handleSend = async (text: string) => {
    if (!text.trim()) return;

    const myPrivate = localStorage.getItem('megachat_private_key');
    if (!myPrivate) {
      alert("NO PRIVATE KEY! Log out and sign up again to generate keys");
      return;
    }

    const clean = selectedUser.username.replace('@', '').trim();
    const { data: receiver } = await supabase
      .from('profiles')
      .select('id, public_key')
      .ilike('username', clean)
      .single();

    if (!receiver?.public_key) {
      alert("Receiver has no public_key, tell him to log out and log in");
      return;
    }

    const encrypted = await encryptMessage(text, myPrivate, receiver.public_key);

    const { data: { user } } = await supabase.auth.getUser();
    if (!user) {
      alert("Not logged in");
      return;
    }

    const { error } = await supabase.from('messages').insert({
      sender_id: user.id,
      receiver_id: receiver.id,
      content: encrypted,
      is_encrypted: true,
      is_read: false,
      message_type: 'user'
    });

    if (error) {
      alert("Insert error: " + error.message);
    } else {
      setInputText('');
      await fetchMessages();
    }
  };

  // 4. Paper Clip Photo Upload with Permission First Time
  const handlePaperClipClick = async () => {
    if (!hasPhotoPermission) {
      const granted = window.confirm("MegaChat-Go needs access to your photos to upload images. Allow access to photos?");
      if (!granted) return;

      try {
        if ('permissions' in navigator) {
          // @ts-ignore
          await navigator.permissions.query({ name: 'camera' as any });
        }
      } catch (e) {
        console.log("Permission query note:", e);
      }

      localStorage.setItem('photo_permission_granted', 'true');
      setHasPhotoPermission(true);
    }

    document.getElementById('photo-input')?.click();
  };

  const handlePhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const { data: { user } } = await supabase.auth.getUser();
    if (!user) {
      alert("Must be logged in to upload media");
      return;
    }

    const fileName = `${user.id}/${Date.now()}_${file.name}`;
    const { error } = await supabase.storage.from('chat-images').upload(fileName, file);

    if (error) {
      // If bucket does not exist or fails, send inline image preview
      const reader = new FileReader();
      reader.onload = async (evt) => {
        const base64Url = evt.target?.result as string;
        await handleSend(`[Image: ${file.name}] ${base64Url}`);
      };
      reader.readAsDataURL(file);
    } else {
      const { data: { publicUrl } } = supabase.storage.from('chat-images').getPublicUrl(fileName);
      await handleSend(publicUrl);
    }
  };

  const handleChatsTabClick = async () => {
    if (activeTab === 'chats') {
      setRefreshing(true);
      if (typeof navigator !== 'undefined' && 'vibrate' in navigator) {
        navigator.vibrate(50);
      }
      await loadProfiles();
      if (selectedUser?.username) {
        await fetchMessages();
      }
      setRefreshing(false);
    } else {
      setActiveTab('chats');
    }
  };

  function getStatusText(profile: Profile) {
    if (!profile) return 'Offline';
    if (profile.is_online) return 'Online';

    if (profile.last_seen) {
      const lastSeen = new Date(profile.last_seen);
      const now = new Date();
      const diffMins = (now.getTime() - lastSeen.getTime()) / 1000 / 60;
      if (diffMins < 30) {
        const timeStr = lastSeen.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
        return `Recently left ${timeStr}`;
      }
    }
    return profile.last_seen_text || 'Offline';
  }

  return (
    <div style={{ maxWidth: 640, margin: '20px auto', fontFamily: 'system-ui, -apple-system, sans-serif', padding: 20, border: '1px solid #ddd', borderRadius: 16, background: '#fff', boxShadow: '0 4px 20px rgba(0,0,0,0.08)' }}>
      {/* Hidden Photo File Input */}
      <input
        id="photo-input"
        type="file"
        accept="image/*,video/*"
        style={{ display: 'none' }}
        onChange={handlePhotoUpload}
      />

      {/* Header */}
      <header style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', borderBottom: '1px solid #eee', paddingBottom: 12 }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
            <h2 style={{ margin: 0, fontSize: 20, color: '#1E1435' }}>MegaChat Go 💬</h2>
            {selectedUser.is_verified && <VerifiedBadge size={18} />}
          </div>
          <div style={{ fontSize: 12, marginTop: 2 }}>
            <span style={{ color: selectedUser.is_online ? '#22C55E' : '#888', fontWeight: selectedUser.is_online ? 'bold' : 'normal' }}>
              {getStatusText(selectedUser)}
            </span>
          </div>
        </div>
        <div style={{ fontSize: 12, color: '#666' }}>
          {currentUser ? `User: ${currentUser.email || currentUser.id.slice(0, 8)}` : 'Not signed in'}
        </div>
      </header>

      {/* Recipient Selector */}
      <div style={{ marginTop: 16, background: '#f8f7fc', padding: 12, borderRadius: 12 }}>
        <label style={{ fontWeight: 600, display: 'block', marginBottom: 6, fontSize: 13, color: '#333' }}>Chat Partner:</label>
        <input
          type="text"
          value={selectedUser.username}
          onChange={(e) => setSelectedUser({ ...selectedUser, username: e.target.value })}
          placeholder="e.g. mark_zuckerberg"
          style={{ width: '100%', padding: '10px 12px', borderRadius: 8, border: '1px solid #ccc', boxSizing: 'border-box' }}
        />
        {profiles.length > 0 && (
          <div style={{ marginTop: 10, display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
            <span style={{ fontSize: 12, color: '#666' }}>Quick Select:</span>
            {profiles.map((p) => {
              const unreadCountForP = unreadCounts[p.id] || 0;
              return (
                <button
                  key={p.id}
                  onClick={() => {
                    setSelectedUser({
                      id: p.id,
                      username: p.username,
                      is_online: p.is_online,
                      last_seen: p.last_seen,
                      last_seen_text: p.last_seen_text,
                      is_verified: p.is_verified
                    });
                    clearUnreadForUser(p.id);
                  }}
                  style={{
                    position: 'relative',
                    fontSize: 12,
                    padding: '4px 10px',
                    borderRadius: 14,
                    border: selectedUser.username === p.username ? '1.5px solid #5E22D2' : '1px solid #ddd',
                    background: selectedUser.username === p.username ? '#eee5ff' : '#fff',
                    cursor: 'pointer',
                    fontWeight: selectedUser.username === p.username ? 'bold' : 'normal',
                    display: 'inline-flex',
                    alignItems: 'center',
                    gap: 3
                  }}
                >
                  @{p.username}
                  {p.is_verified && <VerifiedBadge size={14} />}
                  {unreadCountForP > 0 && (
                    <span style={{ marginLeft: 4, background: '#FF3B30', color: '#fff', fontSize: 10, borderRadius: 10, padding: '1px 6px', fontWeight: 'bold' }}>
                      {unreadCountForP}
                    </span>
                  )}
                </button>
              );
            })}
          </div>
        )}
      </div>

      {/* Messages Feed */}
      <div style={{ height: 320, border: '1px solid #eee', borderRadius: 12, padding: 12, overflowY: 'auto', background: '#fafafa', marginTop: 16, marginBottom: 16, opacity: refreshing ? 0.6 : 1 }}>
        {messages.length === 0 ? (
          <div style={{ textAlign: 'center', color: '#888', marginTop: 120, fontSize: 14 }}>
            {refreshing ? 'Refreshing messages...' : `No messages yet with @${selectedUser.username}. Send an encrypted message!`}
          </div>
        ) : (
          messages.map((m) => {
            if (m.message_type === 'system') {
              return (
                <div key={m.id || Math.random()} style={{ display: 'flex', justifyContent: 'center', margin: '8px 0' }}>
                  <div style={{ background: '#FEF3C7', color: '#92400E', fontSize: 12, padding: '4px 14px', borderRadius: 16, border: '1px solid #FCD34D', fontWeight: 500 }}>
                    🔑 {m.plain || m.content}
                  </div>
                </div>
              );
            }

            const isMe = m.sender_id === currentUser?.id;
            return (
              <div key={m.id || Math.random()} style={{ display: 'flex', justifyContent: isMe ? 'flex-end' : 'flex-start', marginBottom: 8 }}>
                <div style={{ maxWidth: '75%', background: isMe ? '#5E22D2' : '#fff', color: isMe ? '#fff' : '#111', padding: '10px 14px', borderRadius: 16, boxShadow: '0 1px 3px rgba(0,0,0,0.08)' }}>
                  <div style={{ fontSize: 14 }}>
                    <LinkifiedText text={m.plain || m.content} isOwn={isMe} />
                  </div>
                  <div style={{ fontSize: 10, opacity: 0.75, textAlign: 'right', marginTop: 4 }}>
                    {m.is_encrypted ? '🔒 E2E Encrypted' : 'Plain'}
                  </div>
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Message Input with Paper Clip Button */}
      <div style={{ display: 'flex', gap: 8, marginBottom: 20, alignItems: 'center' }}>
        <button
          onClick={handlePaperClipClick}
          title="Attach photo/video"
          style={{ padding: '10px 12px', background: '#f0EEf9', border: '1px solid #ddd', borderRadius: 8, cursor: 'pointer', fontSize: 16 }}
        >
          📎
        </button>
        <input
          type="text"
          value={inputText}
          onChange={(e) => setInputText(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter') handleSend(inputText);
          }}
          placeholder={`Type encrypted message to @${selectedUser.username}...`}
          style={{ flex: 1, padding: '10px 14px', borderRadius: 8, border: '1px solid #ccc' }}
        />
        <button
          onClick={() => handleSend(inputText)}
          style={{ padding: '10px 22px', background: '#5E22D2', color: '#fff', border: 'none', borderRadius: 8, cursor: 'pointer', fontWeight: 600 }}
        >
          Send
        </button>
      </div>

      {/* Bottom Navigation */}
      <nav style={{ display: 'flex', justifyContent: 'space-around', borderTop: '1px solid #eee', paddingTop: 12, background: '#fff' }}>
        <button
          onClick={handleChatsTabClick}
          style={{ position: 'relative', border: 'none', background: 'none', cursor: 'pointer', color: activeTab === 'chats' ? '#5E22D2' : '#777', fontWeight: activeTab === 'chats' ? 'bold' : 'normal', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 2 }}
        >
          <div style={{ position: 'relative', display: 'inline-block' }}>
            <span style={{ fontSize: 20 }}>💬</span>
            {totalUnread > 0 && (
              <span
                style={{
                  position: 'absolute',
                  top: -4,
                  right: -8,
                  backgroundColor: '#FF3B30',
                  color: '#ffffff',
                  fontSize: 11,
                  fontWeight: 'bold',
                  borderRadius: '50%',
                  minWidth: 18,
                  height: 18,
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  padding: '0 4px',
                  boxShadow: '0 0 0 2px #fff'
                }}
              >
                {totalUnread > 9 ? '9+' : totalUnread}
              </span>
            )}
          </div>
          <span style={{ fontSize: 11 }}>Chats</span>
        </button>

        <button
          onClick={() => setActiveTab('updates')}
          style={{ border: 'none', background: 'none', cursor: 'pointer', color: activeTab === 'updates' ? '#5E22D2' : '#777', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 2 }}
        >
          <span style={{ fontSize: 20 }}>📢</span>
          <span style={{ fontSize: 11 }}>Updates</span>
        </button>

        <button
          onClick={() => setActiveTab('peeps')}
          style={{ border: 'none', background: 'none', cursor: 'pointer', color: activeTab === 'peeps' ? '#5E22D2' : '#777', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 2 }}
        >
          <span style={{ fontSize: 20 }}>👥</span>
          <span style={{ fontSize: 11 }}>Peeps</span>
        </button>

        <button
          onClick={() => setActiveTab('profile')}
          style={{ border: 'none', background: 'none', cursor: 'pointer', color: activeTab === 'profile' ? '#5E22D2' : '#777', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 2 }}
        >
          <span style={{ fontSize: 20 }}>👤</span>
          <span style={{ fontSize: 11 }}>Profile</span>
        </button>
      </nav>
    </div>
  );
}
