# Supabase and LiveKit setup

The Android app now has a Supabase client/auth repository foundation and a LiveKit room manager. The LiveKit signing secret is deliberately kept server-side.

## Android build configuration

Provide these Gradle properties locally (for example in `~/.gradle/gradle.properties`) or as CI Gradle project properties:

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
GOOGLE_WEB_CLIENT_ID=YOUR_WEB_OAUTH_CLIENT_ID.apps.googleusercontent.com
```

Do not commit credentials or put a Supabase service-role key, Google client secret, or LiveKit API secret in the Android app. The publishable Supabase key is intended for client use; protect all user data with Row Level Security.

## Supabase Auth and Google

1. Create or select the Supabase project.
2. Enable Email authentication.
3. Enable Google under Authentication → Providers.
4. Configure Google OAuth clients in Google Cloud: Android client IDs for the app's package name and signing SHA-1 fingerprints, plus a Web client ID for native ID-token exchange.
5. Register the Web client ID in Supabase's Google provider settings and use that Web client ID as `GOOGLE_WEB_CLIENT_ID`.
6. Add the Supabase URL and publishable key to the Gradle properties above.

## LiveKit

1. Create a LiveKit Cloud project or deploy a LiveKit server.
2. Configure these secrets for the Supabase Edge Function (never in Android):
   - `LIVEKIT_URL` — the LiveKit WebSocket URL (wss://…)
   - `LIVEKIT_API_KEY`
   - `LIVEKIT_API_SECRET`
3. Deploy `supabase/functions/livekit-token/index.ts` as the `livekit-token` Edge Function.
4. Keep JWT verification enabled for this function. It verifies the caller's Supabase session and issues a short-lived, room-scoped LiveKit token using the authenticated user's ID.
5. The Android `LiveKitTokenProvider` must call this function with the user's authenticated Supabase session and pass the returned `serverUrl` and `participantToken` to `LiveKitRoomManager`.

## Migration status

The Jami implementation is still present while call sites, canvas transport, and voice-note delivery are migrated. Do not delete the Jami modules or AAR until those paths have working LiveKit/Supabase replacements and the Android build/tests pass.
