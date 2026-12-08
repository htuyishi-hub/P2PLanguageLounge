# Live room text chat

The live room has two complementary message paths:

- Supabase Postgres stores durable room chat history.
- The connected LiveKit room distributes each saved message to participants over the reliable `isano.chat.v1` data topic.

Messages are persisted first. A successful database insert is required before the app broadcasts the message. If a participant is offline or reconnecting, their room history can be loaded again from Supabase.

## Access control

`public.live_room_messages` has RLS enabled. Only active room enrollees and the room creator can read or send messages. Inserts must use the authenticated user's own `auth.uid()` as `sender_id`. Anonymous users have no table grants. There are no client update/delete grants.

`translated_body` is an optional field reserved for future translation assistance. No automatic translation provider is configured or claimed at this stage; the original message remains the source of truth.

## Android integration

- `LiveRoomChatRepository` loads and persists messages through the authenticated Supabase REST API.
- `LiveKitRoomClient` publishes reliable room-wide chat packets and exposes received data events.
- `LiveRoomChatController` joins those paths and de-duplicates the sender's echoed packet against the saved message.
- `LiveRoomChatPanel` is the Compose UI component intended to be embedded in both learner and teacher live screens.

The panel must only be opened after the authenticated user has joined a real LiveKit room and has an active room enrolment or is the room creator. Do not populate it with simulated participants or sample messages.
