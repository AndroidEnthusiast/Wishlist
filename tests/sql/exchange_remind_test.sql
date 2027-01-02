-- Checks the reminders to draw a name (supabase-exchange.sql, owner 2 January 2027) on a local PostgreSQL.
-- Needs the scripts up to supabase-together.sql (wl_news) and a pretend net.http_post. Last line: ALL EXCHANGE REMINDER CHECKS OK.
\set ON_ERROR_STOP 1
\set QUIET 1
create or replace function pg_temp.ok(c boolean, what text) returns void language plpgsql as $$
begin if c is not true then raise exception 'FAIL %', what; end if; end $$;
create or replace function pg_temp.fails(q text, what text) returns void language plpgsql as $$
begin execute q; raise exception 'FAIL % (was accepted)', what;
exception when others then if sqlerrm like 'FAIL%' then raise; end if; end $$;

-- Four people: A organises, B, C and D take part. All but D have a push address.
insert into wl_profiles (id, token, name, code)
  select rpad(u, 20, u), 'tok' || u, 'N' || u, 'CODE' || u from unnest(array['A','B','C','D']) u;
insert into wl_push (id, token) select rpad(u, 20, u), 'push' || u from unnest(array['A','B','C']) u;
create or replace function pg_temp.seed(p_gx text, p_day date, p_drawn timestamptz) returns void language plpgsql as $$
begin
  insert into wl_gx (id, link, name, organiser, day, drawn_at, created_at) values (p_gx, 'LINK' || p_gx, 'Family', rpad('A', 20, 'A'), p_day, p_drawn, now() - interval '10 days');
  insert into wl_gx_members (gx_id, profile, gives_to)
    select p_gx, rpad(u.a, 20, u.a), case when p_drawn is null then null else rpad(u.b, 20, u.b) end from (values ('A','B'),('B','C'),('C','D'),('D','A')) u(a, b);
end $$;
create or replace function pg_temp.news(p_gx text, p_kind text) returns text language sql as $$
  select coalesce(string_agg(left(profile, 1) || who, ',' order by profile), '') from wl_gx_news where gx_id = p_gx and kind = p_kind $$;

-- ---------- 1. The organiser sends a reminder ----------
select pg_temp.seed('GX1', current_date + 30, now());
select pg_temp.ok((wl_gx_json('GX1', rpad('A', 20, 'A'))->>'reminded') = 'false', 'not reminded yet');
select pg_temp.ok(wl_gx_json('GX1', rpad('B', 20, 'B'))->'reminded' = 'null'::jsonb, 'others don''t learn about it');
select wl_gx_open(rpad('B', 20, 'B'), 'tokB', 'GX1') is not null;
select pg_temp.fails($q$select wl_gx_remind(rpad('B', 20, 'B'), 'tokB', 'GX1')$q$, 'only the organiser');
select pg_temp.fails($q$select wl_gx_remind(rpad('A', 20, 'A'), 'wrong', 'GX1')$q$, 'only with the right token');
delete from wl_news;
select pg_temp.ok(wl_gx_remind(rpad('A', 20, 'A'), 'tokA', 'GX1'), 'sent');
select pg_temp.ok(pg_temp.news('GX1', 'remind') = 'C,D', 'only who hasn''t drawn, never the organiser');
select pg_temp.ok((select string_agg(left(profile, 1), ',' order by profile) from wl_news where kind = 'gx') = 'C', 'a phone with a push address is woken');
select pg_temp.ok((wl_gx_json('GX1', rpad('A', 20, 'A'))->>'reminded') = 'true', 'sent today');
select pg_temp.ok(not wl_gx_remind(rpad('A', 20, 'A'), 'tokA', 'GX1'), 'once a day');
update wl_gx set reminded_on = current_date - 1 where id = 'GX1';
select pg_temp.ok(wl_gx_remind(rpad('A', 20, 'A'), 'tokA', 'GX1'), 'again the next day');
select pg_temp.ok(pg_temp.news('GX1', 'remind') = 'C,D', 'a new one replaces the old one');
select wl_gx_open(rpad('C', 20, 'C'), 'tokC', 'GX1') is not null;
select pg_temp.ok(pg_temp.news('GX1', 'remind') = 'D', 'drawing takes the reminder away');
select wl_gx_open(rpad('D', 20, 'D'), 'tokD', 'GX1') is not null;
update wl_gx set reminded_on = null where id = 'GX1';
select pg_temp.ok(wl_gx_remind(rpad('A', 20, 'A'), 'tokA', 'GX1') and pg_temp.news('GX1', 'remind') = '', 'everyone has drawn: nobody is told');
select pg_temp.ok((select reminded_on is null from wl_gx where id = 'GX1'), '... and it doesn''t count');

-- ---------- 2. What the server tells the organiser by itself ----------
select pg_temp.seed('FAR', current_date + 19, now() - interval '30 days');
select pg_temp.seed('NEAR', current_date + 18, now() - interval '30 days');
select pg_temp.seed('LATE2', current_date + 10, now() - interval '2 days');
select pg_temp.seed('LATE3', current_date + 10, now() - interval '3 days');
select pg_temp.seed('NODATE2', null, now() - interval '2 days');
select pg_temp.seed('NODATE3', null, now() - interval '3 days');
select pg_temp.seed('PAST', current_date - 1, now() - interval '30 days');
select pg_temp.seed('WAIT19', current_date + 19, null);
select pg_temp.seed('WAIT18', current_date + 18, null);
select pg_temp.seed('WAITNO', null, null);
select wl_gx_open(rpad('B', 20, 'B'), 'tokB', 'NEAR') is not null;
select wl_gx_remind_run();
select pg_temp.ok(pg_temp.news('FAR', 'late') = '', '19 days before: not yet');
select pg_temp.ok(pg_temp.news('NEAR', 'late') = 'A2', '18 days before: how many, and only the organiser');
select pg_temp.ok(pg_temp.news('LATE2', 'late') = '' and pg_temp.news('LATE3', 'late') = 'A3', 'a late draw: 3 days after its start');
select pg_temp.ok(pg_temp.news('NODATE2', 'late') = '' and pg_temp.news('NODATE3', 'late') = 'A3', 'no date: 3 days after its start');
select pg_temp.ok(pg_temp.news('PAST', 'late') = '', 'never after the date');
select pg_temp.ok(pg_temp.news('WAIT19', 'start') = '' and pg_temp.news('WAIT18', 'start') = 'A' and pg_temp.news('WAITNO', 'start') = '', 'the draw hasn''t started: 18 days before');
delete from wl_gx_news;
select wl_gx_remind_run();
select pg_temp.ok((select count(*) from wl_gx_news) = 0, 'each once');
-- The date moves far away: it may be told again when it comes near.
select wl_gx_settings(rpad('A', 20, 'A'), 'tokA', 'NEAR', 'Family', null, '', current_date + 40, 'plain', '');
select pg_temp.ok((select not late_told from wl_gx where id = 'NEAR'), 'a later date starts over');
-- The last one draws: the organiser's reminder goes.
update wl_gx set day = current_date + 18 where id = 'NEAR';
select wl_gx_remind_run();
select pg_temp.ok(pg_temp.news('NEAR', 'late') = 'A2', 'told again');
select wl_gx_open(rpad('C', 20, 'C'), 'tokC', 'NEAR') is not null, wl_gx_open(rpad('D', 20, 'D'), 'tokD', 'NEAR') is not null;
select pg_temp.ok(pg_temp.news('NEAR', 'late') = '', 'everyone has drawn: it goes');

-- ---------- 3. A new invite link ----------
select wl_gx_new_link(rpad('A', 20, 'A'), 'tokA', 'NEAR', 'newlinknewlink000001');
select pg_temp.ok(wl_gx_info('LINKNEAR') is null and wl_gx_info('NEWLINKNEWLINK000001') is not null, 'the old link stops, the new one works');
select pg_temp.fails($q$select wl_gx_new_link(rpad('A', 20, 'A'), 'tokA', 'NEAR', 'short')$q$, 'a link has to be long');
select pg_temp.fails($q$select wl_gx_new_link(rpad('B', 20, 'B'), 'tokB', 'NEAR', 'newlinknewlink000002')$q$, 'only the organiser makes a new link');
set role anon;
select pg_temp.fails($q$select wl_gx_late('NEAR')$q$, 'who hasn''t drawn is not for everyone');
select pg_temp.fails($q$select wl_gx_remind_run()$q$, 'the timer is not for everyone');
reset role;

\echo ALL EXCHANGE REMINDER CHECKS OK
