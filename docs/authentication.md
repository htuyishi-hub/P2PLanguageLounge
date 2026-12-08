# Android authentication setup

Language Lounge uses Supabase Auth as its only account identity provider.

## Local Android configuration

Copy `local.properties.example` to `local.properties` in the repository root. Do not commit the real `local.properties` file.

The Supabase URL and publishable key are already supplied as safe project defaults in the Android library build configuration. They can be overridden locally or in CI with:

- `SUPABASE_URL`
- `SUPABASE_PUBLISHABLE_KEY`

Google sign-in requires a Google OAuth **Web application** client ID:

- Set `GOOGLE_WEB_CLIENT_ID` in `local.properties`.
- Enable Google under the Language Lounge Supabase project's Authentication providers.
- Configure the matching Google Web client ID and client secret in Supabase.
- The client ID configured in the app must be the same Web client ID used by the Supabase Google provider.

Google sign-in obtains a Google ID token using Android Credential Manager and exchanges it with Supabase Auth. The Google token is not used as the app's session. Supabase issues and manages the app session.

## Authentication behaviour

- Email/password registration calls Supabase Auth sign-up.
- If email confirmation is enabled, the app asks the user to confirm their email before signing in.
- Email/password login uses the Supabase password token endpoint.
- Google login exchanges a Google ID token through Supabase Auth.
- Access and refresh tokens are encrypted using an AES key held by Android Keystore before being persisted in app-private storage.
- The app refreshes expired sessions using the Supabase refresh-token endpoint.
- Signing out revokes the Supabase session and clears the locally stored session.

## Profile access

After authentication, the app upserts the user's own row in `public.profiles`. The table's RLS policies permit a signed-in user to read, create, and update only the row whose `id` equals `auth.uid()`.

Do not use user-editable Auth metadata to grant teacher, moderator, or administrator permissions. Those roles require a separately controlled authorization design.

## Google sign-in prerequisites

The Google button reports a configuration error until `GOOGLE_WEB_CLIENT_ID` is set and Google is enabled in the Supabase dashboard. No fake or placeholder sign-in is performed.
