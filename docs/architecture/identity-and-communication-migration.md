# Identity and Communication Migration

## Decision

Replace the legacy Jami/OpenDHT identity and communication architecture with:

- **Supabase Auth** as the only account identity and session authority.
- **Supabase Postgres + Row Level Security** for user-owned profiles, enrolments, classes, messages metadata, and presence records.
- **LiveKit** for authenticated real-time audio/video rooms.
- **Supabase Storage** for user-authorized voice-note and learning media files.
- **Supabase Realtime** or a server-backed messaging channel for chat and presence events where appropriate.

The Android application remains Kotlin + Jetpack Compose. This is a platform migration, not a web-only replacement.

## Current implementation findings

The current `main` branch contains:

- Jami wrapper classes under `core-engine/src/main/java/net/jami/jamiclient/`.
- Jami engine contracts and implementation under `core-engine/.../engine/jami/`.
- Jami-dependent onboarding through `CloudIdentityManager`, a username + four-digit PIN lockbox, and Jami account archive creation.
- A legacy PostgREST vault repository that writes to `public.user_vaults` using a publishable key without a user session. This is incompatible with the current locked-down table permissions and must not be re-enabled as an authentication mechanism.
- A Google Drive identity-backup implementation that stores Jami key archives.
- A Live Lounge ViewModel that defaults to `InMemoryP2PManager` and simulates peers and successful connections. These are demo behaviours, not real presence or communication.
- Voice-note code that transports Base64 payloads through a Jami data channel.
- A teacher live-class screen that must be audited for mock participants and simulated session state.

No Jami AAR or JAR file appears in the current repository tree. The generic `core-engine/libs` fileTree declaration should still be removed or narrowed when dependencies are updated, rather than treated as proof that a binary is present.

## Migration invariants

1. No Jami SDK, wrapper, source code, imports, adapters, runtime behaviour, or Jami-specific identity remains in the finished repository.
2. Supabase Auth user IDs are the canonical account identifiers. Usernames are profile attributes, not authentication secrets.
3. No client-side service-role or secret key. Mobile clients use a publishable key and the signed-in user's session.
4. Every user-owned table and storage object has explicit RLS/Storage policies. Authenticated access alone is not sufficient; ownership and membership must be checked.
5. LiveKit tokens are issued only by a trusted server-side function after validating the Supabase session and checking class membership / teacher permissions.
6. Mock peer discovery and fake connection success are removed from production paths. Demo fixtures, if retained for previews, must be isolated and clearly identified as test data.
7. Existing database records are preserved. No table truncation, destructive migration, or bulk rewrite is part of this work.

## Existing data preservation

The Language Lounge Supabase project currently has 15 rows in `public.user_vaults` and 0 rows in `public.identities` (last inspected 2026-12-08). Public/anonymous access to those legacy tables has been revoked. Keep the records intact while determining whether any contain recoverable user data.

Do not attempt to authenticate users by restoring the old four-digit PIN flow. Do not copy opaque encrypted archives into new profile fields. If a safe, user-authorized recovery path is identified, document and test it separately before migrating anything.

## Implementation sequence

### 1. Identity foundation
- Add the supported Supabase Kotlin Auth client and configure the Android deep-link callback.
- Replace username/PIN lockbox onboarding with Supabase email/password and Google sign-in.
- Persist and restore Supabase sessions securely using the SDK's supported storage.
- Create a profile row linked to `auth.users.id`; keep optional learner/teacher details separate from authentication.
- Add database migrations and ownership-based RLS policies.
- Test sign-up, sign-in, sign-out, session restoration, invalid credentials, and profile isolation.

### 2. Communication foundation
- Add a LiveKit client integration compatible with the Android toolchain.
- Create server-side room-token issuance with Supabase JWT verification and class/room authorization.
- Replace Jami calls and swarm state with LiveKit room lifecycle and participant state.
- Replace Jami data-channel voice-note delivery with authenticated storage and message metadata.
- Connect collaborative canvas events to an authenticated realtime transport or LiveKit data channel, with room authorization.

### 3. Remove legacy implementation
- Remove Jami wrappers, engine contract/implementation, identity archive encryption and backup, Jami-specific voice-note transport, obsolete dependencies, tests, strings, and documentation.
- Remove fake in-memory peer discovery from production wiring.
- Search source, resources, Gradle files, tests, workflows, and documentation for residual Jami/OpenDHT references.

### 4. Verification
- Run unit tests and Android debug assembly.
- Verify Supabase auth and RLS with two separate test users.
- Verify unauthorized users cannot join a class or obtain a LiveKit token.
- Verify voice notes and collaborative sessions work across two real devices/accounts.
- Confirm the repository contains no Jami implementation or dependency.

## Release gate

Do not describe the migration as complete until the Android app builds, the real authentication and communication flows pass end-to-end tests, the authorization checks are verified, and the repository-wide legacy scan is clean.
