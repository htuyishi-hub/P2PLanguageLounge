# Identity and Communication Architecture

## Decisions

- Supabase Auth is the only account identity and session authority.
- Supabase Postgres with Row Level Security stores profiles, teacher approvals, rooms, enrolments, and persistent room messages.
- A trusted Supabase Edge Function validates the user's access token and room permissions before issuing short-lived LiveKit tokens.
- LiveKit provides real-time audio/video and reliable in-room data delivery.
- The Android client is Kotlin + Jetpack Compose. The migration applies to the Android application, not only a web client.

## Implemented foundation

- Email/password and Google ID-token exchange through Supabase Auth.
- Encrypted local session persistence using Android Keystore.
- Owner-scoped profile records.
- Learning-room and enrolment tables with RLS.
- Room creation rules: authenticated members may create community and practice rooms; teacher-led rooms require an approved teacher role.
- LiveKit token issuance checks the authenticated user, room status, creator/teacher authority, and active enrolment.
- Persistent live-room text messages with RLS membership checks.
- Android room directory, room creation, enrolment, LiveKit join lifecycle, and a shared in-room text panel.

## Remaining integration and verification

1. Configure the LiveKit server URL, API key, and API secret as Supabase Edge Function secrets. Never place the API secret in the Android app.
2. Verify two-account room discovery, creation, membership, token authorization, and denial cases.
3. Render actual local and remote LiveKit video tracks in the room screen.
4. Exercise audio/video publication, participant presence, reconnects, and clean room exit on two physical devices.
5. Connect collaborative whiteboard events to the authenticated LiveKit data channel before describing the whiteboard as collaborative.
6. Run the Android test suite and debug APK build after all integration changes.

## Data preservation and security

- Existing legacy vault records are preserved; no destructive migration or truncation is part of this work.
- Mobile clients use only the Supabase publishable key and the signed-in user's access token.
- Teacher authority is stored in controlled database records, not user-editable profile metadata.
- Room tokens are short-lived and issued server-side only after authorization.
- RLS is required for every exposed user-owned table. Authenticated access alone is not sufficient.

## Release gate

Do not call the migration complete until the Android app builds, the real authentication and communication flows pass end-to-end tests, the authorization checks are verified with separate accounts, and the remaining room media and reconnect behaviours are validated.
