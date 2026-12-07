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
-- Nobody reads either through the app or the web pages: both tables are locked (no policies). Claude reads them only
-- through wl_reports_read with the reports password (3. below; owner, 7 December 2026: "Don't use the service key: make
-- a read-only reports function with its own password"). The password opens nothing else and can't change anything.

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

-- ---------- 3. Reading them: one read-only function with its own password ----------
-- The password is made by the server the first time this script runs (a long random code, shown once in the results
-- below the editor), and only its scrambled form (sha256) is kept. Claude sends it in the request header
-- "x-reports-key" (a network secret of Claude's environment, never in chat or the project). 10 wrong guesses an hour
-- from one internet address and that address is refused for the rest of the hour.
-- A new password (if the old one ever leaked): run only this line:  select wl_reports_pass_new() as reports_password;
create table if not exists wl_reports_pass (
  id int primary key check (id = 1),
  hash text not null,
  made_at timestamptz not null default now()
);
alter table wl_reports_pass enable row level security;
revoke all on wl_reports_pass from anon;

create or replace function wl_reports_pass_new()
returns text language plpgsql volatile security definer set search_path = public as $$
declare v text := replace(gen_random_uuid()::text, '-', '') || replace(gen_random_uuid()::text, '-', '');
begin
  insert into wl_reports_pass (id, hash, made_at) values (1, encode(sha256(convert_to(v, 'UTF8')), 'hex'), now())
    on conflict (id) do update set hash = excluded.hash, made_at = now();
  return v;
end $$;
revoke all on function wl_reports_pass_new() from public;
revoke all on function wl_reports_pass_new() from anon;

-- [p_what]: 'health' (the last 14 days per shop and day), 'list' (the newest 30 reports, without their pages) or
-- 'page' (report [p_id]'s page). Only reads.
create or replace function wl_reports_read(p_what text, p_id bigint default null)
returns jsonb language plpgsql volatile security definer set search_path = public as $$
declare v_key text; v_ip text := wl_limit_ip(); v_wrong int;
begin
  select n into v_wrong from wl_limits where actor = v_ip and action = 'reports_wrong' and win = date_trunc('hour', now());
  if coalesce(v_wrong, 0) >= 10 then raise exception 'rate_limited' using hint = 'Please try again in a moment'; end if;
  begin
    v_key := nullif(current_setting('request.headers', true), '')::json ->> 'x-reports-key';
  exception when others then v_key := null;
  end;
  if v_key is null or not exists (select 1 from wl_reports_pass where hash = encode(sha256(convert_to(v_key, 'UTF8')), 'hex')) then
    -- Counted, not raised (an error would undo the count).
    if v_ip <> '' then
      insert into wl_limits (actor, action, win, n) values (v_ip, 'reports_wrong', date_trunc('hour', now()), 1)
        on conflict (actor, action, win) do update set n = wl_limits.n + 1;
    end if;
    return jsonb_build_object('error', 'wrong_password');
  end if;
  if p_what = 'health' then
    return coalesce((select jsonb_agg(to_jsonb(h) order by h.day desc, h.host) from wl_shop_health h where h.day >= current_date - 14), '[]'::jsonb);
  elsif p_what = 'list' then
    return coalesce((select jsonb_agg(to_jsonb(r) - 'page' order by r.id desc)
      from (select * from wl_price_reports order by id desc limit 30) r), '[]'::jsonb);
  elsif p_what = 'page' then
    return (select jsonb_build_object('id', id, 'page', page) from wl_price_reports where id = p_id);
  end if;
  return jsonb_build_object('error', 'unknown');
end $$;
revoke all on function wl_reports_read(text, bigint) from public;
grant execute on function wl_reports_read(text, bigint) to anon;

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
insert into public.wl_versions (script, version, run_at) values ('supabase-reports.sql', 2, now())
  on conflict (script) do update set version = excluded.version, run_at = now();

-- The reports password, shown ONCE in the results under the editor: copy the long code into the secure form Claude
-- opens (never into a chat). Running the script again keeps the password and shows "Already set".
select coalesce((select 'Already set (made ' || to_char(made_at, 'DD Mon YYYY') || '): nothing to copy' from wl_reports_pass where id = 1),
  wl_reports_pass_new()) as reports_password;
