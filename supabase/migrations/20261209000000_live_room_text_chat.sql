create table if not exists public.live_room_messages (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.learning_rooms(id) on delete cascade,
  sender_id uuid not null references auth.users(id) on delete cascade,
  sender_name text not null default 'Learner'
    check (length(trim(sender_name)) between 1 and 80),
  body text not null check (length(trim(body)) between 1 and 4000),
  translated_body text,
  created_at timestamptz not null default now()
);
create index if not exists live_room_messages_room_created_idx
  on public.live_room_messages(room_id, created_at desc);
alter table public.live_room_messages enable row level security;

drop policy if exists "Room members can read live messages" on public.live_room_messages;
create policy "Room members can read live messages"
  on public.live_room_messages for select to authenticated
  using (
    exists (
      select 1 from public.room_enrollments e
      where e.room_id = live_room_messages.room_id
        and e.user_id = (select auth.uid())
        and e.status = 'active'
    )
    or exists (
      select 1 from public.learning_rooms r
      where r.id = live_room_messages.room_id
        and r.created_by = (select auth.uid())
    )
  );

drop policy if exists "Room members can send live messages" on public.live_room_messages;
create policy "Room members can send live messages"
  on public.live_room_messages for insert to authenticated
  with check (
    sender_id = (select auth.uid())
    and (
      exists (
        select 1 from public.room_enrollments e
        where e.room_id = live_room_messages.room_id
          and e.user_id = (select auth.uid())
          and e.status = 'active'
      )
      or exists (
        select 1 from public.learning_rooms r
        where r.id = live_room_messages.room_id
          and r.created_by = (select auth.uid())
      )
    )
  );

revoke all on public.live_room_messages from anon, authenticated, public;
grant select, insert on public.live_room_messages to authenticated;
do $$
begin
  if exists (select 1 from pg_publication where pubname = 'supabase_realtime')
     and not exists (
       select 1 from pg_publication_tables
       where pubname = 'supabase_realtime'
         and schemaname = 'public'
         and tablename = 'live_room_messages'
     ) then
    alter publication supabase_realtime add table public.live_room_messages;
  end if;
end $$;
