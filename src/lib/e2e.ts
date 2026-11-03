function base64ToBuffer(b64: string): ArrayBuffer {
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes.buffer;
}

function bufferToBase64(buf: ArrayBuffer): string {
  const bytes = new Uint8Array(buf);
  let bin = '';
  bytes.forEach((b) => (bin += String.fromCharCode(b)));
  return btoa(bin);
}

export async function generateKeys() {
  const kp = await crypto.subtle.generateKey(
    { name: "ECDH", namedCurve: "P-256" },
    true,
    ["deriveKey", "deriveBits"]
  );
  const pub = await crypto.subtle.exportKey("spki", kp.publicKey);
  const priv = await crypto.subtle.exportKey("pkcs8", kp.privateKey);
  return {
    publicKeyString: bufferToBase64(pub),
    privateKeyString: bufferToBase64(priv)
  };
}

export function savePrivateKey(s: string) {
  if (typeof localStorage === 'undefined') return;
  localStorage.setItem('megachat_private_key', s);
}

export function getPrivateKey(): string | null {
  if (typeof localStorage === 'undefined') return null;
  return localStorage.getItem('megachat_private_key');
}

export function saveUserKeys(userId: string, privateKey: string, publicKey: string) {
  if (typeof localStorage === 'undefined') return;
  localStorage.setItem(`megachat_private_key_${userId}`, privateKey);
  localStorage.setItem(`megachat_public_key_${userId}`, publicKey);
  localStorage.setItem('megachat_private_key', privateKey);
  localStorage.setItem('megachat_public_key', publicKey);
}

export function getUserPrivateKey(userId: string): string | null {
  if (typeof localStorage === 'undefined') return null;
  return localStorage.getItem(`megachat_private_key_${userId}`);
}

export function getUserPublicKey(userId: string): string | null {
  if (typeof localStorage === 'undefined') return null;
  return localStorage.getItem(`megachat_public_key_${userId}`);
}

export function preserveKeysOnLogout() {
  if (typeof localStorage === 'undefined') return;
  const keysToKeep: string[] = [];
  for (let i = 0; i < localStorage.length; i++) {
    const k = localStorage.key(i);
    if (k && (k.startsWith('megachat_private_key') || k.startsWith('megachat_public_key'))) {
      keysToKeep.push(k);
    }
  }

  const saved: Record<string, string> = {};
  keysToKeep.forEach((k) => {
    const val = localStorage.getItem(k);
    if (val) saved[k] = val;
  });

  localStorage.clear();

  Object.entries(saved).forEach(([k, v]) => {
    localStorage.setItem(k, v);
  });
}

async function importPub(s: string): Promise<CryptoKey> {
  if (s.trim().startsWith('{')) {
    const j = JSON.parse(s);
    return crypto.subtle.importKey("jwk", j, { name: "ECDH", namedCurve: "P-256" }, true, []);
  }
  return crypto.subtle.importKey("spki", base64ToBuffer(s), { name: "ECDH", namedCurve: "P-256" }, true, []);
}

async function importPriv(s: string): Promise<CryptoKey> {
  if (s.trim().startsWith('{')) {
    const j = JSON.parse(s);
    return crypto.subtle.importKey("jwk", j, { name: "ECDH", namedCurve: "P-256" }, true, ["deriveKey", "deriveBits"]);
  }
  return crypto.subtle.importKey("pkcs8", base64ToBuffer(s), { name: "ECDH", namedCurve: "P-256" }, true, ["deriveKey", "deriveBits"]);
}

export async function encryptMessage(text: string, myPriv: string, theirPub: string): Promise<string> {
  const myP = await importPriv(myPriv);
  const theirP = await importPub(theirPub);
  const bits = await crypto.subtle.deriveBits({ name: "ECDH", public: theirP }, myP, 256);
  const aes = await crypto.subtle.importKey("raw", bits, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const enc = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, aes, new TextEncoder().encode(text));
  const comb = new Uint8Array(iv.length + enc.byteLength);
  comb.set(iv, 0);
  comb.set(new Uint8Array(enc), iv.length);
  return bufferToBase64(comb.buffer);
}

export async function decryptMessage(b64: string, myPriv: string, theirPub: string): Promise<string> {
  try {
    const comb = new Uint8Array(base64ToBuffer(b64));
    const iv = comb.slice(0, 12);
    const data = comb.slice(12);
    const myP = await importPriv(myPriv);
    const theirP = await importPub(theirPub);
    const bits = await crypto.subtle.deriveBits({ name: "ECDH", public: theirP }, myP, 256);
    const aes = await crypto.subtle.importKey("raw", bits, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
    const dec = await crypto.subtle.decrypt({ name: "AES-GCM", iv }, aes, data);
    return new TextDecoder().decode(dec);
  } catch {
    return b64;
  }
}
