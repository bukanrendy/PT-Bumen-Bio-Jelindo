-- Bumen Bio Jelindo - Supabase PostgreSQL Schema & Row-Level Security (RLS)
-- Jalankan script ini di Supabase Dashboard -> SQL Editor.

create extension if not exists "pgcrypto";

-- 1. Enum peran pengguna
do $$ begin
  create type public.user_role as enum ('customer', 'driver', 'admin');
exception
  when duplicate_object then null;
end $$;

-- 2. Tabel profil pengguna terhubung ke auth.users
create table if not exists public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  email text not null unique,
  display_name text not null default 'Pengguna BBJ',
  phone text not null default '',
  role public.user_role not null default 'customer',
  vehicle_plate text not null default '',
  vehicle_type text not null default '',
  bank_name text not null default 'BCA',
  bank_account text not null default '',
  balance bigint not null default 0 check (balance >= 0),
  driver_available boolean not null default false,
  current_lat double precision not null default -6.2088,
  current_lng double precision not null default 106.8456,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 3. Trigger otomatis saat user mendaftar via Supabase Auth
-- Role 'admin' tidak bisa dipilih sendiri dari client; hanya diangkat langsung via SQL oleh pemilik.
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  requested_role text;
  safe_role public.user_role;
begin
  requested_role := coalesce(new.raw_user_meta_data ->> 'role', 'customer');
  if new.email = 'bukanrendy@gmail.com' then
    safe_role := 'admin';
  elsif requested_role = 'driver' then
    safe_role := 'driver';
  else
    safe_role := 'customer';
  end if;

  insert into public.profiles (id, email, display_name, role)
  values (
    new.id,
    new.email,
    coalesce(nullif(new.raw_user_meta_data ->> 'full_name', ''), split_part(new.email, '@', 1)),
    safe_role
  )
  on conflict (id) do nothing;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute procedure public.handle_new_user();

-- Helper cek admin
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role = 'admin'
  );
$$;

-- Helper cek driver
create or replace function public.is_driver()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role = 'driver'
  );
$$;

alter table public.profiles enable row level security;

drop policy if exists "profiles_select_self_or_admin" on public.profiles;
create policy "profiles_select_self_or_admin"
  on public.profiles for select
  using (auth.uid() = id or public.is_admin());

drop policy if exists "profiles_update_self_safe" on public.profiles;
create policy "profiles_update_self_safe"
  on public.profiles for update
  using (auth.uid() = id or public.is_admin())
  with check (
    public.is_admin() or (
      auth.uid() = id
      and role <> 'admin'
      and balance = (select p.balance from public.profiles p where p.id = auth.uid())
    )
  );

-- 4. Tabel harga & banner promo global
create table if not exists public.pricing (
  id text primary key default 'current',
  price_per_liter bigint not null default 8500 check (price_per_liter between 1000 and 500000),
  price_per_jerigen bigint not null default 155000 check (price_per_jerigen between 10000 and 5000000),
  liters_per_jerigen bigint not null default 18,
  min_jerigen bigint not null default 5,
  min_liters bigint not null default 100,
  promo_banner_title text not null default 'Harga Spesial Jelantah Bersih',
  promo_banner_subtitle text not null default 'Gratis jemput mulai 5 jerigen (18L) atau 100 liter. Transfer cepat hari yang sama!',
  updated_by text not null default 'system',
  updated_at timestamptz not null default now()
);

insert into public.pricing (id) values ('current') on conflict (id) do nothing;

alter table public.pricing enable row level security;

drop policy if exists "pricing_read_authenticated" on public.pricing;
create policy "pricing_read_authenticated"
  on public.pricing for select
  using (auth.role() = 'authenticated');

drop policy if exists "pricing_admin_write" on public.pricing;
create policy "pricing_admin_write"
  on public.pricing for all
  using (public.is_admin())
  with check (public.is_admin());

-- 5. Tabel lokasi live driver (non-PII untuk peta)
create table if not exists public.drivers (
  driver_id uuid primary key references auth.users (id) on delete cascade,
  display_name text not null,
  vehicle_plate text not null default '',
  vehicle_type text not null default 'Motor Box',
  driver_available boolean not null default false,
  current_lat double precision not null default -6.2088,
  current_lng double precision not null default 106.8456,
  completed_pickups bigint not null default 0,
  updated_at timestamptz not null default now()
);

alter table public.drivers enable row level security;

drop policy if exists "drivers_read_available_or_owner_or_admin" on public.drivers;
create policy "drivers_read_available_or_owner_or_admin"
  on public.drivers for select
  using (driver_available = true or driver_id = auth.uid() or public.is_admin());

drop policy if exists "drivers_upsert_owner_or_admin" on public.drivers;
create policy "drivers_upsert_owner_or_admin"
  on public.drivers for insert
  with check (driver_id = auth.uid() or public.is_admin());

drop policy if exists "drivers_update_owner_or_admin" on public.drivers;
create policy "drivers_update_owner_or_admin"
  on public.drivers for update
  using (driver_id = auth.uid() or public.is_admin())
  with check (driver_id = auth.uid() or public.is_admin());

-- 6. Tabel pesanan penjemputan
create table if not exists public.orders (
  id uuid primary key default gen_random_uuid(),
  order_code text not null unique,
  customer_id uuid not null references auth.users (id),
  customer_name text not null,
  customer_phone text not null default '',
  driver_id uuid references auth.users (id),
  driver_name text,
  driver_plate text,
  driver_vehicle text,
  driver_lat double precision,
  driver_lng double precision,
  eta_minutes bigint,
  pickup_address text not null,
  pickup_lat double precision not null,
  pickup_lng double precision not null,
  estimated_liters bigint not null default 0,
  estimated_jerigen bigint not null default 0,
  pricing_unit text not null default 'jerigen',
  applied_price_per_liter bigint not null default 8500,
  applied_price_per_jerigen bigint not null default 155000,
  estimated_total bigint not null default 0,
  schedule_label text not null default 'Jemput Sekarang',
  notes text not null default '',
  actual_liters bigint,
  actual_jerigen bigint,
  actual_total bigint,
  weigh_proof_base64 text,
  customer_approved_weigh boolean not null default false,
  payout_method text not null default '',
  payout_proof_ref text,
  status text not null default 'searching',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.orders enable row level security;

drop policy if exists "orders_select_scoped" on public.orders;
create policy "orders_select_scoped"
  on public.orders for select
  using (
    customer_id = auth.uid()
    or driver_id = auth.uid()
    or (status = 'searching' and public.is_driver())
    or public.is_admin()
  );

drop policy if exists "orders_insert_customer" on public.orders;
create policy "orders_insert_customer"
  on public.orders for insert
  with check (customer_id = auth.uid() and status = 'searching');

drop policy if exists "orders_update_scoped" on public.orders;
create policy "orders_update_scoped"
  on public.orders for update
  using (
    customer_id = auth.uid()
    or driver_id = auth.uid()
    or (status = 'searching' and public.is_driver())
    or public.is_admin()
  );

-- 7. Tabel buku besar transaksi (immutable)
create table if not exists public.transactions (
  id uuid primary key default gen_random_uuid(),
  tx_code text not null unique,
  order_id uuid not null references public.orders (id),
  order_code text not null,
  customer_id uuid not null references auth.users (id),
  customer_name text not null,
  driver_id uuid references auth.users (id),
  driver_name text not null default '-',
  actual_liters bigint not null default 0,
  actual_jerigen bigint not null default 0,
  amount bigint not null default 0,
  payout_method text not null default '',
  payout_proof_ref text not null default '',
  verified_by text not null default '',
  created_at timestamptz not null default now()
);

alter table public.transactions enable row level security;

drop policy if exists "transactions_select_scoped" on public.transactions;
create policy "transactions_select_scoped"
  on public.transactions for select
  using (customer_id = auth.uid() or driver_id = auth.uid() or public.is_admin());

drop policy if exists "transactions_insert_admin" on public.transactions;
create policy "transactions_insert_admin"
  on public.transactions for insert
  with check (public.is_admin());
