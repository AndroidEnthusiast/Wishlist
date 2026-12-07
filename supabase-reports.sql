-- Price reports and the shop health list (owner, 7 December 2026, version 2.352: "a price checker that is never wrong
-- silently"; docs/decisions/prices.md, last section). Run this ONCE in Supabase: SQL Editor -> New query -> paste -> Run.
-- Run it AFTER supabase-limits.sql (it uses its limits). Safe to run again. It only adds: nothing that exists changes.
--
-- 1. Price reports: "Price is wrong?" on a wish's page sends the shop's page (trimmed on the phone: no scripts or
--    styles, the shop's product data kept, at most 300 KB), its link, the wish's price, what the app read and the app's
--    version. No name, no phone's id, nothing from anyone's lists (owner's choice). At most 10 a day per internet
--    address (scrambled, as in supabase-limits.sql) and 200 a day in all; deleted after 60 days.
-- 2. The shop health list: phones send, once a day, how their price checks went per shop (only the shop's name, e.g.
--    "zalando.nl", and counts). Kept 60 days.
-- Nobody reads either through the app or the web pages: both tables are locked (no policies); only Claude reads them,
-- with the project's secret key (docs/MAP.md "Price reports and shop health").

-- ---------- 1. Price reports ----------
create table if not exists wl_price_reports (
  id bigserial primary key,
  at timestamptz not null default now(),
  url text not null,
  wish_price numeric,
  wish_cur text not null default '',
  read_price numeric,
  read_src text not null default '',
  read_check text not null default '',
  app text not null default '',
  page text not null default ''
);
alter table wl_price_reports enable row level security;
revoke all on wl_price_reports from anon;

create or replace function wl_price_report(p_url text, p_wish_price numeric, p_wish_cur text, p_read_price numeric,
  p_read_src text, p_read_check text, p_app text, p_page text)
returns void language plpgsql volatile security definer set search_path = public as $$
begin
  -- Only a shop's web address, and never more than the phone may send.
  if p_url is null or p_url !~* '^https?://[^/\s]+' or length(p_url) > 2000 then raise exception 'bad_url'; end if;
  if length(coalesce(p_page, '')) > 300000 then raise exception 'too_big'; end if;
  perform wl_limit_hit(wl_limit_ip(), 'price_report', 10, 'day');
  perform wl_limit_hit('everyone', 'price_report', 200, 'day');
  insert into wl_price_reports (url, wish_price, wish_cur, read_price, read_src, read_check, app, page)
  values (p_url, p_wish_price, left(coalesce(p_wish_cur, ''), 3), p_read_price, left(coalesce(p_read_src, ''), 20),
    left(coalesce(p_read_check, ''), 20), left(coalesce(p_app, ''), 20), coalesce(p_page, ''));
  -- Old reports go (60 days, owner).
  delete from wl_price_reports where at < now() - interval '60 days';
end $$;
revoke all on function wl_price_report(text, numeric, text, numeric, text, text, text, text) from public;
grant execute on function wl_price_report(text, numeric, text, numeric, text, text, text, text) to anon;

-- ---------- 2. The shop health list ----------
create table if not exists wl_shop_health (
  day date not null default current_date,
  host text not null,
  ok int not null default 0,       -- a price read
  none int not null default 0,     -- the page has no price (sizes with their own price, a page without one)
  fail int not null default 0,     -- the page couldn't be loaded or read
  blocked int not null default 0,  -- the shop refused the phone
  doubt int not null default 0,    -- the cross-check doubted the price (never changed on a wish)
  primary key (day, host)
);
alter table wl_shop_health enable row level security;
revoke all on wl_shop_health from anon;

-- [p_rows]: [{"h": "zalando.nl", "ok": 3, "none": 0, "fail": 1, "blocked": 0, "doubt": 0}, …], at most 60 shops.
create or replace function wl_shop_health_add(p_rows jsonb)
returns void language plpgsql volatile security definer set search_path = public as $$
declare r jsonb;
begin
  if jsonb_typeof(p_rows) is distinct from 'array' or jsonb_array_length(p_rows) > 60 then raise exception 'bad_rows'; end if;
  perform wl_limit_hit(wl_limit_ip(), 'shop_health', 10, 'day');
  for r in select * from jsonb_array_elements(p_rows) loop
    -- Only a shop's name ("zalando.nl"), and counts a phone could really have.
    if coalesce(r->>'h', '') !~ '^[a-z0-9.-]{3,100}$' then continue; end if;
    insert into wl_shop_health as s (day, host, ok, none, fail, blocked, doubt)
    values (current_date, r->>'h',
      least(greatest(coalesce((r->>'ok')::int, 0), 0), 500), least(greatest(coalesce((r->>'none')::int, 0), 0), 500),
      least(greatest(coalesce((r->>'fail')::int, 0), 0), 500), least(greatest(coalesce((r->>'blocked')::int, 0), 0), 500),
      least(greatest(coalesce((r->>'doubt')::int, 0), 0), 500))
    on conflict (day, host) do update set ok = s.ok + excluded.ok, none = s.none + excluded.none,
      fail = s.fail + excluded.fail, blocked = s.blocked + excluded.blocked, doubt = s.doubt + excluded.doubt;
  end loop;
  delete from wl_shop_health where day < current_date - 60;
end $$;
revoke all on function wl_shop_health_add(jsonb) from public;
grant execute on function wl_shop_health_add(jsonb) to anon;

-- Version stamp (owner, 18 November 2026; docs/MAP.md "Server script versions"): records on the server which version
-- of this script was run. Raise the number below with every change to this script: the daily check on GitHub
-- (.github/workflows/server-check.yml) compares it with the server and opens an issue when it is behind.
-- Only script names and numbers: nothing about people. Safe to run again.
create table if not exists public.wl_versions (script text primary key, version int not null, run_at timestamptz not null default now());
alter table public.wl_versions enable row level security;
revoke all on public.wl_versions from anon;
create or replace function public.wl_script_versions() returns jsonb
  language sql stable security definer set search_path = public
  as $$ select coalesce(jsonb_object_agg(script, version), '{}'::jsonb) from public.wl_versions $$;
grant execute on function public.wl_script_versions() to anon;
insert into public.wl_versions (script, version, run_at) values ('supabase-reports.sql', 1, now())
  on conflict (script) do update set version = excluded.version, run_at = now();
