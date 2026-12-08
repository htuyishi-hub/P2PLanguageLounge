-- Restrict table-level grants to the operations used by authenticated clients.
revoke all on public.learning_rooms, public.room_enrollments from anon, authenticated, public;
grant select, insert, update on public.learning_rooms to authenticated;
grant select, insert, update on public.room_enrollments to authenticated;
