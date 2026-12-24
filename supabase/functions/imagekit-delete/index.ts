// Supabase Edge Function: imagekit-delete
// Deletes ImageKit files server-side for authenticated owners of the media row (or app owner).
// Required Supabase Secrets:
//   - IMAGEKIT_PRIVATE_KEY (server-side ONLY — never shipped in Android app)
//   - SUPABASE_URL (auto-provided by Supabase Edge runtime)
//   - SUPABASE_ANON_KEY (auto-provided by Supabase Edge runtime)
//   - SUPABASE_SERVICE_ROLE_KEY (auto-provided by Supabase Edge runtime, used for ownership lookup)

const FILE_ID_REGEX = /^[A-Za-z0-9_-]{6,128}$/;
const MAX_BATCH_SIZE = 25;

function jsonResponse(body: Record<string, unknown>, status: number): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json",
      "Cache-Control": "no-store",
    },
  });
}

async function verifySupabaseUser(authHeader: string | null): Promise<{ id: string; jwt: string } | null> {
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
    console.error("imagekit-delete: missing SUPABASE_URL or SUPABASE_ANON_KEY");
    return null;
  }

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
  return { id: userId, jwt };
}

async function supabaseGetJson(pathAndQuery: string, jwtFallback: string): Promise<Array<Record<string, unknown>> | null> {
  const supabaseUrl = (Deno.env.get("SUPABASE_URL") ?? "").replace(/\/+$/, "");
  const serviceRoleKey = (Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "").trim();
  const anonKey = (Deno.env.get("SUPABASE_ANON_KEY") ?? "").trim();
  const authToken = serviceRoleKey || jwtFallback;
  const apiKey = serviceRoleKey || anonKey;

  const resp = await fetch(`${supabaseUrl}/rest/v1/${pathAndQuery}`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${authToken}`,
      apikey: apiKey,
    },
  });
  if (!resp.ok) {
    return null;
  }
  const data = await resp.json().catch(() => null);
  return Array.isArray(data) ? data : null;
}

async function isAppOwner(userId: string, jwt: string): Promise<boolean> {
  const rows = await supabaseGetJson(
    `profiles?select=is_owner&id=eq.${encodeURIComponent(userId)}&limit=1`,
    jwt,
  );
  return rows?.[0]?.is_owner === true;
}

async function userOwnsFileId(userId: string, fileId: string, jwt: string): Promise<boolean> {
  const enc = encodeURIComponent(fileId);
  const arrFilter = encodeURIComponent(`{${fileId}}`);

  const checks: Array<{ path: string; ownerKeys: string[] }> = [
    {
      path: `messages?select=sender_id&or=(provider_file_id.eq.${enc},provider_file_ids.cs.${arrFilter})&limit=5`,
      ownerKeys: ["sender_id"],
    },
    {
      path: `posts?select=user_id,author_id&or=(provider_file_id.eq.${enc},provider_file_ids.cs.${arrFilter})&limit=5`,
      ownerKeys: ["user_id", "author_id"],
    },
    {
      path: `waves?select=admin_id&or=(provider_file_id.eq.${enc},provider_file_ids.cs.${arrFilter})&limit=5`,
      ownerKeys: ["admin_id"],
    },
    {
      path: `official_announcements?select=created_by&provider_file_id=eq.${enc}&limit=5`,
      ownerKeys: ["created_by"],
    },
  ];

  for (const check of checks) {
    const rows = await supabaseGetJson(check.path, jwt);
    if (!rows || rows.length === 0) continue;
    for (const row of rows) {
      for (const key of check.ownerKeys) {
        if (typeof row[key] === "string" && row[key] === userId) {
          return true;
        }
      }
    }
  }

  return false;
}

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method !== "POST" && req.method !== "DELETE") {
    return jsonResponse({ error: "Method not allowed" }, 405);
  }

  const user = await verifySupabaseUser(req.headers.get("Authorization"));
  if (!user) {
    return jsonResponse({ error: "Unauthorized: valid Supabase session required" }, 401);
  }

  const privateKey = (Deno.env.get("IMAGEKIT_PRIVATE_KEY") ?? "").trim();
  if (!privateKey) {
    console.error("imagekit-delete: IMAGEKIT_PRIVATE_KEY secret is not configured");
    return jsonResponse({ error: "Media deletion service is not configured" }, 500);
  }

  const payload = await req.json().catch(() => null) as Record<string, unknown> | null;
  if (!payload) {
    return jsonResponse({ error: "Invalid JSON body" }, 400);
  }

  const rawIds: string[] = [];
  if (typeof payload.file_id === "string") rawIds.push(payload.file_id);
  if (typeof payload.fileId === "string") rawIds.push(payload.fileId);
  if (Array.isArray(payload.file_ids)) {
    for (const item of payload.file_ids) {
      if (typeof item === "string") rawIds.push(item);
    }
  }
  if (Array.isArray(payload.fileIds)) {
    for (const item of payload.fileIds) {
      if (typeof item === "string") rawIds.push(item);
    }
  }

  const uniqueIds = Array.from(new Set(rawIds.map((id) => id.trim()).filter(Boolean)));
  if (uniqueIds.length === 0) {
    return jsonResponse({ error: "Missing file_id or file_ids" }, 400);
  }
  if (uniqueIds.length > MAX_BATCH_SIZE) {
    return jsonResponse({ error: `Too many file IDs (max ${MAX_BATCH_SIZE})` }, 400);
  }
  for (const id of uniqueIds) {
    if (!FILE_ID_REGEX.test(id)) {
      return jsonResponse({ error: "Invalid ImageKit fileId format" }, 400);
    }
  }

  const ownerBypass = await isAppOwner(user.id, user.jwt);
  const basicAuth = btoa(`${privateKey}:`);
  const results: Array<{ fileId: string; status: number; deleted: boolean; error?: string }> = [];

  for (const fileId of uniqueIds) {
    if (!ownerBypass) {
      const owns = await userOwnsFileId(user.id, fileId, user.jwt);
      if (!owns) {
        results.push({ fileId, status: 403, deleted: false, error: "Forbidden: caller does not own this media file" });
        continue;
      }
    }

    try {
      const ikResp = await fetch(`https://api.imagekit.io/v1/files/${encodeURIComponent(fileId)}`, {
        method: "DELETE",
        headers: {
          Authorization: `Basic ${basicAuth}`,
        },
      });
      if (ikResp.status === 200 || ikResp.status === 204) {
        results.push({ fileId, status: ikResp.status, deleted: true });
      } else if (ikResp.status === 404) {
        results.push({ fileId, status: 404, deleted: true, error: "Already deleted" });
      } else {
        const text = await ikResp.text().catch(() => "");
        results.push({ fileId, status: ikResp.status, deleted: false, error: text.slice(0, 300) || `HTTP ${ikResp.status}` });
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : "Network error";
      results.push({ fileId, status: 502, deleted: false, error: msg.slice(0, 300) });
    }
  }

  const allOk = results.every((r) => r.deleted);
  const anyForbidden = results.some((r) => r.status === 403);
  const status = allOk ? 200 : (anyForbidden && results.every((r) => r.status === 403) ? 403 : 207);

  return jsonResponse({ deleted: allOk, results }, status);
});
