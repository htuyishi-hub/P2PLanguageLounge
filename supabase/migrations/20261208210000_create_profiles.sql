-- Language Lounge profile foundation.
-- Existing legacy identity/vault rows are intentionally untouched.

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text,
  username text unique,
  avatar_url text,
  ui_language text not null default 'en',
  learning_language text,
  explanation_language text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint profiles_username_length
    check (username is null or char_length(username) between 3 and 30)
);

alter table public.profiles enable row level security;

drop policy if exists "Users can read their own profile" on public.profiles;
drop policy if exists "Users can create their own profile" on public.profiles;
drop policy if exists "Users can update their own profile" on public.profiles;

create policy "Users can read their own profile"
  on public.profiles for select to authenticated
  using ((select auth.uid()) = id);

create policy "Users can create their own profile"
  on public.profiles for insert to authenticated
  with check ((select auth.uid()) = id);

create policy "Users can update their own profile"
  on public.profiles for update to authenticated
  using ((select auth.uid()) = id)
  with check ((select auth.uid()) = id);

revoke all privileges on table public.profiles from anon, authenticated, public;
grant select, insert, update on table public.profiles to authenticated;

-- Keep the legacy vault tables intact but inaccessible through the Data API.
revoke all privileges on table public.identities from anon, authenticated, public;
revoke all privileges on table public.user_vaults from anon, authenticated, public;
