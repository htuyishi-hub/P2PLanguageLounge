import { createClient } from "npm:@supabase/supabase-js@2";
import { AccessToken } from "npm:livekit-server-sdk@2.9.6";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

Deno.serve(async (request: Request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (request.method !== "POST") {
    return Response.json({ error: "Method not allowed" }, { status: 405, headers: corsHeaders });
  }

  const authorization = request.headers.get("Authorization");
  if (!authorization?.startsWith("Bearer ")) {
    return Response.json({ error: "Authentication required" }, { status: 401, headers: corsHeaders });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const supabaseKey = Deno.env.get("SUPABASE_ANON_KEY");
  const liveKitUrl = Deno.env.get("LIVEKIT_URL");
  const liveKitApiKey = Deno.env.get("LIVEKIT_API_KEY");
  const liveKitApiSecret = Deno.env.get("LIVEKIT_API_SECRET");
  if (!supabaseUrl || !supabaseKey || !liveKitUrl || !liveKitApiKey || !liveKitApiSecret) {
    return Response.json({ error: "Realtime service is not configured" }, { status: 503, headers: corsHeaders });
  }

  const supabase = createClient(supabaseUrl, supabaseKey, {
    global: { headers: { Authorization: authorization } },
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: { user }, error: authError } = await supabase.auth.getUser();
  if (authError || !user) {
    return Response.json({ error: "Invalid or expired session" }, { status: 401, headers: corsHeaders });
  }

  let roomName: string;
  try {
    const body = await request.json();
    roomName = typeof body.roomName === "string" ? body.roomName.trim() : "";
  } catch {
    return Response.json({ error: "Invalid request body" }, { status: 400, headers: corsHeaders });
  }
  if (!roomName || roomName.length > 96 || !/^[a-zA-Z0-9:_-]+$/.test(roomName)) {
    return Response.json({ error: "Invalid room name" }, { status: 400, headers: corsHeaders });
  }

  const token = new AccessToken(liveKitApiKey, liveKitApiSecret, {
    identity: user.id,
    ttl: "15m",
  });
  token.addGrant({
    roomJoin: true,
    room: roomName,
    canPublish: true,
    canSubscribe: true,
    canPublishData: true,
  });

  return Response.json(
    { serverUrl: liveKitUrl, participantToken: await token.toJwt() },
    { headers: { ...corsHeaders, "Content-Type": "application/json" } },
  );
});
