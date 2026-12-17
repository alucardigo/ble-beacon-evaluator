-- BLE Beacon Evaluator — Initial Schema
-- Run against a new Supabase project (free tier)

-- Devices (each phone/tablet running the app)
create table devices (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  model text,
  android_version text,
  app_version text,
  language text default 'zh',
  created_at timestamptz default now(),
  last_seen timestamptz default now()
);

-- Beacon catalog
create table beacons (
  id uuid primary key default gen_random_uuid(),
  uuid_str text,          -- iBeacon UUID (formatted with dashes)
  major int,
  minor int,
  mac text,               -- BLE MAC address
  name text,              -- BLE advertised name
  vendor text,            -- e.g. "Minew"
  model text,             -- e.g. "E5", "H5 Pro"
  firmware text,
  first_seen timestamptz default now(),
  last_seen timestamptz default now(),
  notes text
);

-- Raw signal measurements (high volume — partitioned by month)
create table beacon_readings (
  id bigserial primary key,
  beacon_id uuid references beacons(id),
  device_id uuid references devices(id),
  rssi smallint not null,
  distance real,            -- estimated distance (meters)
  tx_power smallint,
  raw_adv_data bytea,       -- raw advertisement bytes
  session_id uuid,           -- if part of a test session
  lat double precision,
  lng double precision,
  created_at timestamptz default now()
);

create index idx_readings_beacon on beacon_readings(beacon_id, created_at desc);
create index idx_readings_device on beacon_readings(device_id, created_at desc);
create index idx_readings_session on beacon_readings(session_id) where session_id is not null;

-- Test sessions (structured test executions)
create table test_sessions (
  id uuid primary key default gen_random_uuid(),
  device_id uuid references devices(id) not null,
  beacon_id uuid references beacons(id),
  protocol text not null,    -- 'range', 'stability', 'multi_beacon', 'obstacle', 'config_cycle', 'endurance', 'custom'
  status text not null default 'pending',  -- 'pending', 'running', 'completed', 'failed', 'cancelled'
  started_at timestamptz,
  completed_at timestamptz,
  summary jsonb,             -- aggregated results
  notes text,
  created_at timestamptz default now()
);

-- Test steps (individual steps within a protocol)
create table test_steps (
  id bigserial primary key,
  session_id uuid references test_sessions(id) not null,
  step_index int not null,
  instruction_key text,       -- i18n key for the instruction
  target_distance_m real,
  duration_s int,
  avg_rssi real,
  min_rssi smallint,
  max_rssi smallint,
  stddev_rssi real,
  detection_rate real,        -- percentage of scan windows with detection
  distance_est real,
  reading_count int default 0,
  started_at timestamptz,
  completed_at timestamptz,
  notes text
);

create index idx_steps_session on test_steps(session_id, step_index);

-- GATT profiles discovered via service discovery
create table gatt_profiles (
  id uuid primary key default gen_random_uuid(),
  beacon_id uuid references beacons(id),
  device_id uuid references devices(id),
  services jsonb not null,   -- [{uuid, characteristics: [{uuid, properties, value}]}]
  discovered_at timestamptz default now(),
  notes text
);

-- Configuration changes via GATT write
create table beacon_configs (
  id bigserial primary key,
  beacon_id uuid references beacons(id) not null,
  device_id uuid references devices(id) not null,
  config_before jsonb,       -- {uuid, major, minor, tx_power, interval, ...}
  config_after jsonb,
  success boolean not null,
  error text,
  created_at timestamptz default now()
);

-- Application logs
create table app_logs (
  id bigserial primary key,
  device_id uuid references devices(id),
  level text not null,       -- 'debug', 'info', 'warn', 'error'
  message text not null,
  context jsonb,
  created_at timestamptz default now()
);

create index idx_logs_device on app_logs(device_id, created_at desc);
create index idx_logs_level on app_logs(level, created_at desc) where level in ('warn', 'error');

-- Device heartbeats
create table device_heartbeats (
  id bigserial primary key,
  device_id uuid references devices(id) not null,
  battery_pct smallint,
  bt_on boolean,
  gps_on boolean,
  wifi boolean,
  uptime_s int,
  scan_active boolean,
  beacons_in_range int,
  created_at timestamptz default now()
);

create index idx_heartbeats_device on device_heartbeats(device_id, created_at desc);

-- RLS: anon can INSERT, service_role can SELECT everything
alter table devices enable row level security;
alter table beacons enable row level security;
alter table beacon_readings enable row level security;
alter table test_sessions enable row level security;
alter table test_steps enable row level security;
alter table gatt_profiles enable row level security;
alter table beacon_configs enable row level security;
alter table app_logs enable row level security;
alter table device_heartbeats enable row level security;

-- INSERT policies for anon (the mobile app)
create policy "anon_insert" on devices for insert to anon with check (true);
create policy "anon_insert" on beacons for insert to anon with check (true);
create policy "anon_insert" on beacon_readings for insert to anon with check (true);
create policy "anon_insert" on test_sessions for insert to anon with check (true);
create policy "anon_insert" on test_steps for insert to anon with check (true);
create policy "anon_insert" on gatt_profiles for insert to anon with check (true);
create policy "anon_insert" on beacon_configs for insert to anon with check (true);
create policy "anon_insert" on app_logs for insert to anon with check (true);
create policy "anon_insert" on device_heartbeats for insert to anon with check (true);

-- UPDATE policies for anon (device last_seen, beacon last_seen, session status)
create policy "anon_update" on devices for update to anon using (true) with check (true);
create policy "anon_update" on beacons for update to anon using (true) with check (true);
create policy "anon_update" on test_sessions for update to anon using (true) with check (true);
create policy "anon_update" on test_steps for update to anon using (true) with check (true);

-- SELECT policies for anon (the app needs to check if device/beacon already exists)
create policy "anon_select" on devices for select to anon using (true);
create policy "anon_select" on beacons for select to anon using (true);
create policy "anon_select" on test_sessions for select to anon using (true);
create policy "anon_select" on test_steps for select to anon using (true);

-- Enable realtime for dashboard subscriptions
alter publication supabase_realtime add table beacon_readings;
alter publication supabase_realtime add table test_sessions;
alter publication supabase_realtime add table device_heartbeats;

-- Data retention: auto-delete old readings and logs (pg_cron)
-- Uncomment after enabling pg_cron extension:
-- select cron.schedule('cleanup_old_readings', '0 3 * * *',
--   $$delete from beacon_readings where created_at < now() - interval '90 days'$$);
-- select cron.schedule('cleanup_old_logs', '0 3 * * *',
--   $$delete from app_logs where created_at < now() - interval '30 days'$$);
-- select cron.schedule('cleanup_old_heartbeats', '0 3 * * *',
--   $$delete from device_heartbeats where created_at < now() - interval '30 days'$$);
