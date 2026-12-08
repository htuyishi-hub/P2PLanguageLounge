-- Stage Two: teacher approval and real, authenticated learning-room assignment.
-- Teacher approval rows are provisioned by trusted administration only.
create table if not exists public.teacher_roles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  status text not null default 'pending' check (status in ('pending','approved','rejected','suspended')),
  approved_at timestamptz,
  created_at timestamptz not null default now()
);
alter table public.teacher_roles enable row level security;
drop policy if exists "Teachers can read their own status" on public.teacher_roles;
create policy "Teachers can read their own status" on public.teacher_roles
  for select to authenticated using ((select auth.uid()) = user_id);
revoke all on public.teacher_roles from anon, authenticated, public;
grant select on public.teacher_roles to authenticated;

create table if not exists public.learning_rooms (
  id uuid primary key default gen_random_uuid(),
  title text not null check (length(trim(title)) between 2 and 120),
  language_code text not null,
  level text not null default 'beginner',
  room_kind text not null default 'teacher_class' check (room_kind in ('teacher_class','practice')),
  status text not null default 'open' check (status in ('open','scheduled','closed')),
  created_by uuid not null references auth.users(id),
  livekit_room_name text not null unique default ('isano-' || replace(gen_random_uuid()::text, '-', '')),
  created_at timestamptz not null default now()
);
create table if not exists public.room_enrollments (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.learning_rooms(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  status text not null default 'active' check (status in ('active','pending','left','removed')),
  joined_at timestamptz not null default now(),
  unique (room_id, user_id)
);
alter table public.learning_rooms enable row level security;
alter table public.room_enrollments enable row level security;

drop policy if exists "Authenticated users can discover open rooms" on public.learning_rooms;
create policy "Authenticated users can discover open rooms" on public.learning_rooms
 for select to authenticated using (status = 'open' or created_by = (select auth.uid()));
drop policy if exists "Approved teachers can create rooms" on public.learning_rooms;
create policy "Approved teachers can create rooms" on public.learning_rooms
 for insert to authenticated with check (
  created_by = (select auth.uid())
  and exists (select 1 from public.teacher_roles t
    where t.user_id = (select auth.uid()) and t.status = 'approved')
);
drop policy if exists "Room owners can update rooms" on public.learning_rooms;
create policy "Room owners can update rooms" on public.learning_rooms
 for update to authenticated using (created_by = (select auth.uid()))
 with check (created_by = (select auth.uid()));

drop policy if exists "Users can read their own enrollments" on public.room_enrollments;
create policy "Users can read their own enrollments" on public.room_enrollments
 for select to authenticated using (user_id = (select auth.uid()));
drop policy if exists "Users can enroll themselves in open rooms" on public.room_enrollments;
create policy "Users can enroll themselves in open rooms" on public.room_enrollments
 for insert to authenticated with check (
  user_id = (select auth.uid())
  and exists (select 1 from public.learning_rooms r
    where r.id = room_id and r.status = 'open')
);
drop policy if exists "Users can leave their own rooms" on public.room_enrollments;
create policy "Users can leave their own rooms" on public.room_enrollments
 for update to authenticated using (user_id = (select auth.uid()))
 with check (user_id = (select auth.uid()));

grant select, insert, update on public.learning_rooms to authenticated;
grant select, insert, update on public.room_enrollments to authenticated;
revoke all on public.learning_rooms, public.room_enrollments from anon, public;
create index if not exists learning_rooms_status_created_idx on public.learning_rooms(status, created_at desc);
create index if not exists room_enrollments_user_status_idx on public.room_enrollments(user_id, status);
create index if not exists room_enrollments_room_status_idx on public.room_enrollments(room_id, status);
