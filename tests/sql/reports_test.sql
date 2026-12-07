-- Price reports and the shop health list (owner, 7 December 2026; supabase-reports.sql): anyone may send, nobody may
-- read through the public key, only shop links are taken, the limits hold, and the health counts add up per shop.
select set_config('request.headers', '{"x-forwarded-for": "10.1.2.3"}', false);
set role anon;
do $$
begin
  perform wl_price_report('https://www.zalando.nl/jacket.html', 63.99, 'EUR', 39.99, 'text', 'differs', '2.352', '<html><body><h1>Jacket</h1></body></html>');
  -- Only a shop's web address.
  begin
    perform wl_price_report('javascript:alert(1)', 1, 'EUR', 1, '', '', '2.352', '');
    raise exception 'a non-web address must be refused';
  exception when others then if sqlerrm <> 'bad_url' then raise; end if;
  end;
  -- Never more than 300 KB of page.
  begin
    perform wl_price_report('https://shop.com/p', 1, 'EUR', 1, '', '', '2.352', repeat('x', 300001));
    raise exception 'a page over 300 KB must be refused';
  exception when others then if sqlerrm <> 'too_big' then raise; end if;
  end;
  -- Nobody reads the reports or the health list with the public key.
  begin
    perform 1 from wl_price_reports;
    raise exception 'anon must not read the reports';
  exception when insufficient_privilege then null;
  end;
  begin
    perform 1 from wl_shop_health;
    raise exception 'anon must not read the health list';
  exception when insufficient_privilege then null;
  end;
  begin
    insert into wl_price_reports (url) values ('https://x.com');
    raise exception 'anon must not write the table directly';
  exception when insufficient_privilege then null;
  end;
end $$;
-- At most 10 a day from one internet address (the bad ones above were refused before they counted).
do $$
declare i int;
begin
  for i in 2..10 loop perform wl_price_report('https://shop.com/p' || i, 1, 'EUR', 1, '', '', '2.352', ''); end loop;
  begin
    perform wl_price_report('https://shop.com/p11', 1, 'EUR', 1, '', '', '2.352', '');
    raise exception 'the 11th report of the day must be refused';
  exception when others then if sqlerrm <> 'rate_limited' then raise; end if;
  end;
end $$;
-- The health list: counts add up per shop and day; anything that isn't a shop's name is left out.
do $$
begin
  perform wl_shop_health_add('[{"h":"zalando.nl","ok":3,"fail":1},{"h":"<b>x</b>","ok":5},{"h":"bol.com","doubt":2,"ok":-4}]'::jsonb);
  perform wl_shop_health_add('[{"h":"zalando.nl","ok":2,"blocked":1,"none":9999}]'::jsonb);
  begin
    perform wl_shop_health_add('{"h":"zalando.nl"}'::jsonb);
    raise exception 'only a list of shops';
  exception when others then if sqlerrm <> 'bad_rows' then raise; end if;
  end;
end $$;
reset role;
do $$
declare r record;
begin
  if (select count(*) from wl_price_reports) <> 10 then raise exception 'ten reports kept, got %', (select count(*) from wl_price_reports); end if;
  if (select read_check from wl_price_reports where url = 'https://www.zalando.nl/jacket.html') <> 'differs' then raise exception 'what the app read is kept'; end if;
  select * into r from wl_shop_health where host = 'zalando.nl';
  if r.ok <> 5 or r.fail <> 1 or r.blocked <> 1 or r.none <> 500 then raise exception 'zalando counts: %', r; end if;
  select * into r from wl_shop_health where host = 'bol.com';
  if r.doubt <> 2 or r.ok <> 0 then raise exception 'bol counts: %', r; end if;
  if (select count(*) from wl_shop_health) <> 2 then raise exception 'only shop names are kept'; end if;
  -- Old ones go after 60 days.
  update wl_price_reports set at = now() - interval '61 days' where url = 'https://shop.com/p2';
  insert into wl_shop_health (day, host) values (current_date - 61, 'old.nl');
end $$;
select set_config('request.headers', '{"x-forwarded-for": "10.9.9.9"}', false);
set role anon;
select wl_price_report('https://shop.com/new', 1, 'EUR', 1, '', '', '2.352', '');
select wl_shop_health_add('[]'::jsonb);
reset role;
do $$
begin
  if exists (select 1 from wl_price_reports where url = 'https://shop.com/p2') then raise exception 'a report over 60 days old goes'; end if;
  if exists (select 1 from wl_shop_health where host = 'old.nl') then raise exception 'health over 60 days old goes'; end if;
end $$;
-- Reading: only with the reports password, only reading, 10 wrong guesses an hour.
create temp table pw as select wl_reports_pass_new() as v;
grant select on pw to anon;
do $$
begin
  if (select length(v) from pw) <> 64 then raise exception 'a long random password'; end if;
  if exists (select 1 from wl_reports_pass where hash = (select v from pw)) then raise exception 'only its scrambled form is kept'; end if;
end $$;
select set_config('request.headers', '{"x-forwarded-for": "10.5.5.5"}', false);
set role anon;
do $$
declare i int; r jsonb;
begin
  begin
    perform wl_reports_pass_new();
    raise exception 'anon must not make a password';
  exception when insufficient_privilege then null;
  end;
  begin
    perform 1 from wl_reports_pass;
    raise exception 'anon must not read the password table';
  exception when insufficient_privilege then null;
  end;
  -- No password, then a wrong one: nothing.
  if wl_reports_read('list') <> '{"error": "wrong_password"}'::jsonb then raise exception 'no password, no reports'; end if;
  perform set_config('request.headers', '{"x-forwarded-for": "10.5.5.5", "x-reports-key": "guess"}', false);
  if wl_reports_read('health') <> '{"error": "wrong_password"}'::jsonb then raise exception 'a wrong password reads nothing'; end if;
  -- The right one reads.
  perform set_config('request.headers', json_build_object('x-forwarded-for', '10.6.6.6', 'x-reports-key', (select v from pw))::text, false);
  r := wl_reports_read('list');
  if jsonb_array_length(r) < 1 or r->0 ? 'page' or (r->0->>'url') is null then raise exception 'the list, without pages: %', r; end if;
  if (wl_reports_read('page', (r->0->>'id')::bigint)->>'page') is null then raise exception 'one report''s page'; end if;
  if jsonb_typeof(wl_reports_read('health')) <> 'array' then raise exception 'the health list'; end if;
  -- 10 wrong guesses an hour from one address, then even the right password waits.
  -- Two wrong ones above, eight more here.
  for i in 1..8 loop
    perform set_config('request.headers', '{"x-forwarded-for": "10.5.5.5", "x-reports-key": "guess"}', false);
    perform wl_reports_read('list');
  end loop;
  perform set_config('request.headers', json_build_object('x-forwarded-for', '10.5.5.5', 'x-reports-key', (select v from pw))::text, false);
  begin
    perform wl_reports_read('list');
    raise exception 'after 10 wrong guesses the address must wait';
  exception when others then if sqlerrm <> 'rate_limited' then raise; end if;
  end;
end $$;
reset role;
-- A new password: the old one stops working.
select set_config('request.headers', json_build_object('x-forwarded-for', '10.7.7.7', 'x-reports-key', (select v from pw))::text, false);
select wl_reports_pass_new();
set role anon;
do $$
begin
  if wl_reports_read('list') <> '{"error": "wrong_password"}'::jsonb then raise exception 'the old password stops working'; end if;
end $$;
reset role;
select 'ALL REPORT CHECKS OK';
