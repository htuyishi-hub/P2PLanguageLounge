import "jsr:@supabase/functions-js/edge-runtime.d.ts";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), {
  status, headers: { ...cors, "Content-Type": "application/json" },
});
function b64url(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}
async function signToken(apiKey: string, secret: string, claims: Record<string, unknown>) {
  const head = b64url(new TextEncoder().encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
  const body = b64url(new TextEncoder().encode(JSON.stringify(claims)));
  const input = new TextEncoder().encode(`${head}.${body}`);
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, input));
  return `${head}.${body}.${b64url(sig)}`;
}
Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json({ error: "Method not allowed" }, 405);
  const base = Deno.env.get("SUPABASE_URL");
  const key = Deno.env.get("SUPABASE_ANON_KEY") ?? Deno.env.get("SUPABASE_PUBLISHABLE_KEY");
  const ws = Deno.env.get("LIVEKIT_URL");
  const lkKey = Deno.env.get("LIVEKIT_API_KEY");
  const lkSecret = Deno.env.get("LIVEKIT_API_SECRET");
  if (!base || !key || !ws || !lkKey || !lkSecret)
    return json({ error: "Live room service is not configured by the administrator." }, 503);

  const auth = req.headers.get("Authorization") ?? "";
  if (!auth.startsWith("Bearer ")) return json({ error: "Sign in is required." }, 401);
  const headers = { apikey: key, Authorization: auth };
  const identityResponse = await fetch(`${base}/auth/v1/user`, { headers });
  if (!identityResponse.ok) return json({ error: "Session expired. Sign in again." }, 401);
  const user = await identityResponse.json();
  if (typeof user?.id !== "string") return json({ error: "Unable to verify account." }, 401);

  let input: { room_id?: string };
  try { input = await req.json(); } catch { return json({ error: "Invalid request." }, 400); }
  if (!input.room_id || !/^[0-9a-f-]{36}$/i.test(input.room_id))
    return json({ error: "A valid room is required." }, 400);

  const roomRes = await fetch(
    `${base}/rest/v1/learning_rooms?id=eq.${encodeURIComponent(input.room_id)}&select=id,title,room_kind,livekit_room_name,created_by,status`,
    { headers }
  );
  if (!roomRes.ok) return json({ error: "Could not verify room access." }, 403);
  const rows = await roomRes.json();
  const room = Array.isArray(rows) ? rows[0] : null;
  if (!room || room.status !== "open") return json({ error: "Room unavailable." }, 404);

  const isHost = room.created_by === user.id;
  if (room.room_kind === "teacher_class" && isHost) {
    const teacherRes = await fetch(
      `${base}/rest/v1/teacher_roles?user_id=eq.${encodeURIComponent(user.id)}&status=eq.approved&select=user_id`,
      { headers }
    );
    if (!teacherRes.ok) return json({ error: "Could not verify teacher approval." }, 403);
    const teachers = await teacherRes.json();
    if (!Array.isArray(teachers) || teachers.length === 0)
      return json({ error: "Teacher approval is required to host this class." }, 403);
  }

  if (!isHost) {
    const enrolledRes = await fetch(
      `${base}/rest/v1/room_enrollments?room_id=eq.${encodeURIComponent(input.room_id)}&user_id=eq.${encodeURIComponent(user.id)}&status=eq.active&select=id`,
      { headers }
    );
    if (!enrolledRes.ok) return json({ error: "Could not verify room membership." }, 403);
    const enrollments = await enrolledRes.json();
    if (!Array.isArray(enrollments) || enrollments.length === 0)
      return json({ error: "Join this room before connecting." }, 403);
  }

  const now = Math.floor(Date.now() / 1000);
  const displayName = room.room_kind === "teacher_class"
    ? (isHost ? "Teacher" : "Learner")
    : (isHost ? "Host" : "Community member");
  const token = await signToken(lkKey, lkSecret, {
    iss: lkKey, sub: user.id, nbf: now - 5, iat: now, exp: now + 900,
    name: displayName,
    video: {
      roomJoin: true, room: room.livekit_room_name, canPublish: true,
      canSubscribe: true, canPublishData: true,
      ...(isHost ? { roomAdmin: true } : {}),
    },
  });
  return json({
    server_url: ws,
    participant_token: token,
    room_id: room.id,
    room_title: room.title,
    room_kind: room.room_kind,
  });
});
