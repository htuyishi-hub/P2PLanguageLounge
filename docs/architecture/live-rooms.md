# Live rooms (Stage Two)

The Android app must request a room token from the authenticated Supabase Edge Function `livekit-room-token`. It must send only the UUID of a room already visible to the signed-in user. The function verifies the Supabase session and room membership before issuing a short-lived LiveKit JWT. Never ship a LiveKit API secret in the Android app.

Required Edge Function secrets (set in Supabase Dashboard > Edge Functions > Secrets):
- `LIVEKIT_URL` — LiveKit project WebSocket URL (wss://...)
- `LIVEKIT_API_KEY`
- `LIVEKIT_API_SECRET`

The function is deployed with JWT verification enabled, but intentionally returns HTTP 503 until all three LiveKit secrets are configured. This avoids fake or insecure room connections.

Teacher approval is controlled by trusted administration through `public.teacher_roles`; ordinary authenticated users can read only their own status and cannot approve themselves. A teacher creates a room only after approval. Learners can discover open rooms and enroll; their active enrollment is required before token issuance.

Room names are opaque generated identifiers, not email addresses or real names. Participant identity in LiveKit is the Supabase user UUID. The function grants a 15-minute token and does not trust a room name supplied by the client.
