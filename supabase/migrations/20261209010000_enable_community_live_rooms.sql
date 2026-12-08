-- Allow authenticated members to host open community and small-group practice rooms.
-- Teacher-led classes remain restricted to approved teachers.
alter table public.learning_rooms
  drop constraint if exists learning_rooms_room_kind_check;
alter table public.learning_rooms
  add constraint learning_rooms_room_kind_check
  check (room_kind in ('teacher_class', 'practice', 'community'));

drop policy if exists "Approved teachers can create rooms" on public.learning_rooms;
drop policy if exists "Authenticated members can create community and practice rooms" on public.learning_rooms;
create policy "Authenticated members can create community and practice rooms"
  on public.learning_rooms
  for insert to authenticated
  with check (
    created_by = (select auth.uid())
    and (
      room_kind in ('community', 'practice')
      or (
        room_kind = 'teacher_class'
        and exists (
          select 1 from public.teacher_roles t
          where t.user_id = (select auth.uid())
            and t.status = 'approved'
        )
      )
    )
  );

create index if not exists learning_rooms_kind_status_created_idx
  on public.learning_rooms(room_kind, status, created_at desc);
