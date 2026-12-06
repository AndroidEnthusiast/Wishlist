-- Checks "Reservations run out" (2.335, supabase-together.sql version 3; docs/decisions/five-features.md part 4) on a
-- local PostgreSQL: after 30 days the app asks on its own "Still buying …?", 7 days to answer, a reminder on day 5,
-- no answer = free; Still buying asks again after 30 days, I bought it never again, Unreserve frees it. Only phones
-- whose app can answer, a reservation from before counting from then; never after the list's own occasion, never a
-- gift exchange giftee's list, never a wish in the bin. Nobody else hears anything. Prints ALL AUTO ASK CHECKS OK.
\set ON_ERROR_STOP 1
\set QUIET 1
create or replace function pg_temp.ok(c boolean, what text) returns void language plpgsql as $$
begin if c is not true then raise exception 'FAIL %', what; end if; end $$;
-- Time travel: every reservation and question made [d] days earlier.
create or replace function pg_temp.later(d int) returns void language sql as $$
  update wl_reservations set created_at = created_at - make_interval(days => d);
  update wl_ask_auto set since = since - make_interval(days => d);
  update wl_asks set created_at = created_at - make_interval(days => d), answered_at = answered_at - make_interval(days => d);
$$;
create or replace function pg_temp.news(dev text, k text) returns int language sql as $$
  select count(*)::int from wl_news where kind = k
    and (device = dev or profile = (select profile from wl_devices where device = dev))
$$;
set role anon;
select wl_create_list('AUTOLST1', 'owner_owner_owner_ow', 'Sam''s list');
select wl_sync_list('AUTOLST1', 'owner_owner_owner_ow', 'L', '[]',
  '[{"id":1,"title":"Lamp"},{"id":2,"title":"Cups"},{"id":3,"title":"Book"},{"id":4,"title":"Old","bin":5}]');
-- New app (can answer): devNew. Old app: devOld. Both reserve.
select pg_temp.ok(wl_ask_auto_on('devNew_devNew'), 'the new app says it can answer');
select pg_temp.ok(not wl_ask_auto_on('x'), 'a short device is refused');
select wl_reserve_item('AUTOLST1', 1, 'devNew_devNew');
select wl_reserve_item('AUTOLST1', 2, 'devOld_devOld');
select wl_reserve_item('AUTOLST1', 4, 'devNew_devNew');
do $$ begin perform 1 from wl_ask_auto; raise exception 'FAIL wl_ask_auto readable';
exception when others then if sqlerrm like 'FAIL%' then raise; end if; end $$;
do $$ begin perform wl_ask_auto_run(); raise exception 'FAIL the timer is callable';
exception when others then if sqlerrm like 'FAIL%' then raise; end if; end $$;
do $$ begin perform wl_ask_gx_giver('devNew_devNew', 'AUTOLST1'); raise exception 'FAIL the exchange helper is callable';
exception when others then if sqlerrm like 'FAIL%' then raise; end if; end $$;

reset role;
select pg_temp.later(29); select wl_ask_expire();
select pg_temp.ok((select count(*) from wl_asks where auto) = 0, 'not before 30 days');
select pg_temp.later(2); select wl_ask_expire();
select pg_temp.ok((select count(*) from wl_asks where auto) = 1, 'after 30 days one question');
select pg_temp.ok(pg_temp.news('devNew_devNew', 'ask_auto') = 1, 'the new app is asked');
select pg_temp.ok(pg_temp.news('devOld_devOld', 'ask_auto') = 0, 'an old app is never asked');
select pg_temp.ok(not exists (select 1 from wl_asks a where a.auto and a.item_id = 4), 'a wish in the bin is not asked');
select pg_temp.ok((select (data->>'until')::timestamptz > now() + interval '6 days' from wl_news where kind = 'ask_auto'), 'the news says 7 days');
select wl_ask_expire();
select pg_temp.ok((select count(*) from wl_asks where auto) = 1, 'asked once, not every 10 minutes');
set role anon;
select pg_temp.ok(jsonb_array_length(wl_ask_mine('devNew_devNew', '')) = 1, 'the question waits in Gifts I reserved');
select pg_temp.ok((wl_ask_mine('devNew_devNew', '')->0->>'auto')::boolean, 'marked as asked by the app');
select (wl_ask_mine('devNew_devNew', '')->0->>'ask')::bigint as q1 \gset
-- someone else may still ask by hand while the app's question is open
select pg_temp.ok(wl_ask('AUTOLST1', 1, 'devC_devC', '', '') = 'ok', 'a question by hand is not blocked by the app''s');
reset role; delete from wl_asks where not auto; set role anon;

-- Still buying: asked again 30 days after the answer; nobody else hears anything
select pg_temp.ok(not wl_ask_reply('devOld_devOld', :q1, 'yes'), 'only the reserver answers');
select pg_temp.ok(not wl_ask_reply('devNew_devNew', :q1, 'maybe'), 'only the three answers');
select pg_temp.ok(wl_ask_reply('devNew_devNew', :q1, 'yes'), 'Still buying');
select pg_temp.ok(not wl_ask_reply('devNew_devNew', :q1, 'free'), 'answered once');
reset role;
select pg_temp.ok((select count(*) from wl_news where kind = 'ask_yes') = 0, 'nobody is told (no asker)');
select pg_temp.ok((select count(*) from wl_reservations where list_code = 'AUTOLST1' and item_id = 1) = 1, 'still reserved');
select pg_temp.later(29); select wl_ask_expire();
select pg_temp.ok((select count(*) from wl_asks where auto and state = 'open') = 0, 'not again within 30 days');
select pg_temp.later(2); select wl_ask_expire();
select pg_temp.ok((select count(*) from wl_asks where auto and state = 'open') = 1, 'asked again after another 30 days');
select id as q2 from wl_asks where auto and state = 'open' \gset

-- day 5: one reminder; day 7: free, the reserver told
select pg_temp.later(4); select wl_ask_expire();
select pg_temp.ok(pg_temp.news('devNew_devNew', 'ask_remind') = 0, 'no reminder before day 5');
select pg_temp.later(1); select wl_ask_expire(); select wl_ask_expire();
select pg_temp.ok(pg_temp.news('devNew_devNew', 'ask_remind') = 1, 'one reminder on day 5');
select pg_temp.ok((select count(*) from wl_reservations where list_code = 'AUTOLST1' and item_id = 1) = 1, 'not free before 7 days');
select pg_temp.later(2); select wl_ask_expire();
select pg_temp.ok((select count(*) from wl_reservations where list_code = 'AUTOLST1' and item_id = 1) = 0, 'free after 7 days without an answer');
select pg_temp.ok((select (data->>'auto')::boolean from wl_news where device = 'devNew_devNew' and kind = 'ask_ended'), 'the reserver: your reservation ended (asked by the app)');
select pg_temp.ok((select count(*) from wl_news where kind = 'ask_free') = 0, 'nobody else is told');

-- I bought it: never asked again
set role anon;
select wl_reserve_item('AUTOLST1', 3, 'devNew_devNew');
reset role; select pg_temp.later(31); select wl_ask_expire(); set role anon;
select (wl_ask_mine('devNew_devNew', 'AUTOLST1')->0->>'ask')::bigint as q3 \gset
select pg_temp.ok(wl_ask_reply('devNew_devNew', :q3, 'bought'), 'I bought it');
reset role;
select pg_temp.ok((select bought_at is not null from wl_reservations where list_code = 'AUTOLST1' and item_id = 3), 'marked as bought');
select pg_temp.later(400); select wl_ask_expire();
select pg_temp.ok((select count(*) from wl_asks where auto and state = 'open') = 0, 'never asked again after I bought it');

-- Unreserve: free at once
set role anon;
select wl_reserve_item('AUTOLST1', 1, 'devNew_devNew');
reset role; select pg_temp.later(31); select wl_ask_expire(); set role anon;
select (wl_ask_mine('devNew_devNew', 'AUTOLST1')->0->>'ask')::bigint as q4 \gset
select pg_temp.ok(wl_ask_reply('devNew_devNew', :q4, 'free'), 'Unreserve');
select pg_temp.ok(not exists (select 1 from jsonb_array_elements(wl_get_reservations('AUTOLST1', 'devNew_devNew')) e where e->>'id' = '1'), 'the gift is free');

-- A reservation from before the update counts from the update (the app's first "can answer")
set role anon;
select wl_reserve_item('AUTOLST1', 1, 'devLate_devLate');
reset role; select pg_temp.later(60); set role anon;
select wl_ask_auto_on('devLate_devLate');
reset role; select wl_ask_expire();
select pg_temp.ok(pg_temp.news('devLate_devLate', 'ask_auto') = 0, 'an old reservation counts from the update');
select pg_temp.later(31); select wl_ask_expire();
select pg_temp.ok(pg_temp.news('devLate_devLate', 'ask_auto') = 1, '30 days after the update it is asked');
delete from wl_reservations where device = 'devLate_devLate';

-- Not after the list's own occasion; a yearly one never passes
set role anon;
select wl_sh_create('AUTOGFT1', 'autokey_autokey_autokey_', 'maker4_maker4_maker4', 'Party');
select wl_sh_put_item('autokey_autokey_autokey_', '{"id":1,"title":"Cake"}'::jsonb);
select wl_sh_set_occasion('autokey_autokey_autokey_', '{"k":"own","n":"Party","d":"2020-01-01"}'::jsonb);
select wl_reserve_item('AUTOGFT1', 1, 'devNew_devNew');
reset role; select pg_temp.later(31); select wl_ask_expire();
select pg_temp.ok(not exists (select 1 from wl_asks where list_code = 'AUTOGFT1'), 'not after the occasion has passed');
set role anon; select wl_sh_set_occasion('autokey_autokey_autokey_', '{"k":"christmas"}'::jsonb); reset role;
select wl_ask_expire();
select pg_temp.ok(exists (select 1 from wl_asks where list_code = 'AUTOGFT1' and auto), 'a Co-op list with a yearly occasion is asked');

-- Never the giftee's list for the person who drew them in a gift exchange
set role anon;
select wl_pf_save('GXGIVERGXGIVERGXGIVE', 'tokG_tokG_tokG_tokG_', 'Gina') as code_g \gset
select wl_pf_save('GXTAKERGXTAKERGXTAKE', 'tokT_tokT_tokT_tokT_', 'Tom') as code_t \gset
select wl_dev_link('GXGIVERGXGIVERGXGIVE', 'tokG_tokG_tokG_tokG_', 'devGina_devGina');
select wl_ask_auto_on('devGina_devGina');
select wl_reserve_item('AUTOLST1', 2, 'devGina_devGina');
reset role;
delete from wl_reservations where list_code = 'AUTOLST1' and item_id = 2 and device = 'devOld_devOld';
insert into wl_reservations (list_code, item_id, device) values ('AUTOLST1', 2, 'devGina_devGina') on conflict do nothing;
insert into wl_gx (id, link, organiser) values ('gxauto1', 'gxautolink1', 'GXGIVERGXGIVERGXGIVE');
insert into wl_gx_members (gx_id, profile, list_code, gives_to) values
  ('gxauto1', 'GXGIVERGXGIVERGXGIVE', null, 'GXTAKERGXTAKERGXTAKE'),
  ('gxauto1', 'GXTAKERGXTAKERGXTAKE', 'AUTOLST1', 'GXGIVERGXGIVERGXGIVE');
select pg_temp.later(31); select wl_ask_expire();
select pg_temp.ok(pg_temp.news('devGina_devGina', 'ask_auto') = 0, 'not on a gift exchange giftee''s list');

-- A phone without reservations is forgotten
select pg_temp.ok(not exists (select 1 from wl_ask_auto where device = 'devLate_devLate'), 'a device without reservations is forgotten');
-- running the script again keeps everything (checked by run.sh)
\echo ALL AUTO ASK CHECKS OK
