// Supabase Edge Function: imagekit-auth
// Generates short-lived ImageKit client-side upload authentication parameters.
// Required Supabase Secrets:
//   - IMAGEKIT_PRIVATE_KEY (server-side ONLY — never shipped in Android app)
//   - SUPABASE_URL (auto-provided by Supabase Edge runtime)
//   - SUPABASE_ANON_KEY (auto-provided by Supabase Edge runtime)

const MAX_EXPIRE_SECONDS = 30 * 60; // 30 minutes max

function jsonResponse(body: Record<string, unknown>, status: number): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json",
      "Cache-Control": "no-store",
    },
  });
}

async function verifySupabaseUser(authHeader: string | null): Promise<{ id: string } | null> {
  if (!authHeader || !authHeader.startsWith("Bearer ")) {
    return null;
  }
  const jwt = authHeader.slice("Bearer ".length).trim();
  if (!jwt || jwt.split(".").length !== 3) {
    return null;
  }

  const supabaseUrl = (Deno.env.get("SUPABASE_URL") ?? "").replace(/\/+$/, "");
  const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
  if (!supabaseUrl || !supabaseAnonKey) {
    console.error("imagekit-auth: missing SUPABASE_URL or SUPABASE_ANON_KEY");
    return null;
  }

  // Verify the JWT against Supabase Auth so forged, expired, or anon keys are rejected.
  const resp = await fetch(`${supabaseUrl}/auth/v1/user`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${jwt}`,
      apikey: supabaseAnonKey,
    },
  });

  if (!resp.ok) {
    return null;
  }

  const user = await resp.json().catch(() => null);
  const userId = typeof user?.id === "string" ? user.id.trim() : "";
  if (!userId) {
    return null;
  }
  return { id: userId };
}

async function hmacSha1Hex(secret: string, message: string): Promise<string> {
  const encoder = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    encoder.encode(secret),
    { name: "HMAC", hash: "SHA-1" },
    false,
    ["sign"],
  );
  const sigBuffer = await crypto.subtle.sign("HMAC", key, encoder.encode(message));
  const sigBytes = new Uint8Array(sigBuffer);
  return Array.from(sigBytes)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method !== "POST" && req.method !== "GET") {
    return jsonResponse({ error: "Method not allowed" }, 405);
  }

  const user = await verifySupabaseUser(req.headers.get("Authorization"));
  if (!user) {
    return jsonResponse({ error: "Unauthorized: valid Supabase session required" }, 401);
  }

  const privateKey = (Deno.env.get("IMAGEKIT_PRIVATE_KEY") ?? "").trim();
  if (!privateKey) {
    console.error("imagekit-auth: IMAGEKIT_PRIVATE_KEY secret is not configured");
    return jsonResponse({ error: "Upload authentication service is not configured" }, 500);
  }

  try {
    const token = crypto.randomUUID();
    const expire = Math.floor(Date.now() / 1000) + MAX_EXPIRE_SECONDS;
    const signature = await hmacSha1Hex(privateKey, `${token}${expire}`);

    return jsonResponse({ token, expire, signature }, 200);
  } catch (err) {
    const msg = err instanceof Error ? err.message : "Unknown error";
    console.error("imagekit-auth: failed to generate signature:", msg);
    return jsonResponse({ error: "Failed to generate upload authentication parameters" }, 500);
  }
});
