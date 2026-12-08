# Isano Language Lounge

Isano is an Android language-learning and live-practice app built with Kotlin and Jetpack Compose.

## Current architecture

- **Supabase Auth** is the account and session authority, including email/password and Google sign-in.
- **Supabase Postgres + Row Level Security** stores profiles, teacher approvals, learning rooms, enrolments, and persistent room messages.
- **Supabase Edge Functions** verify the signed-in user and room membership before issuing short-lived LiveKit access tokens.
- **LiveKit** provides real-time audio/video rooms and reliable data packets for in-room communication.
- **Android Keystore-backed session storage** protects locally persisted Supabase sessions.

## Android modules

- `:app`: navigation, onboarding, Academy, Community, Live Lounge, and room chat.
- `:core-engine`: Supabase authentication, room directory, LiveKit session client, and persistent room chat.
- `:feature-canvas`: local practice whiteboard components. Collaborative whiteboard transport is not yet connected.

## Live room flow

1. A signed-in member discovers open rooms from Supabase.
2. Members can create community or practice rooms. Teacher-led classes require an approved teacher role enforced by database policy.
3. Joining a room creates or reactivates the user's enrolment, then requests a short-lived LiveKit token from the authenticated Edge Function.
4. LiveKit carries audio/video and real-time chat packets. Supabase stores chat history so participants can catch up after reconnecting.
5. Room messages are restricted by RLS to active room members and the room creator.

## Build and verification

```bash
./gradlew test
./gradlew assembleDebug
```

The app still requires a configured LiveKit project and the Supabase Edge Function secrets `LIVEKIT_URL`, `LIVEKIT_API_KEY`, and `LIVEKIT_API_SECRET` before real media sessions can be tested end to end. Google sign-in also requires its Web OAuth client ID and the matching Supabase Google provider configuration.

## Release gate

A successful CI build is not the same as a tested release. Verify signup, sign-in, session restoration, room creation, room authorization, two-device audio/video, persistent chat, reconnect behaviour, and RLS isolation before onboarding external teachers or learners.
