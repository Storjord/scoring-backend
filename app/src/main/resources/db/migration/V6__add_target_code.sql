-- A target that isn't hosted has a target code, which a phone joins with (R5, R25).
-- Codes are unique among targets of competitions that aren't finished. No competition
-- can be finished yet, so for now they are unique among all targets.
alter table target
    add column target_code text unique check (target_code ~ '^[2-9A-HJKMNP-Z]{6}$');

-- Targets made before this migration get a code. random() is weak, but these rows
-- only exist in local databases: nothing is deployed yet (#23).
update target
set target_code = (select string_agg(substr('23456789ABCDEFGHJKMNPQRSTUVWXYZ', 1 + floor(random() * 31)::int, 1), '')
                   from generate_series(1, 6 + 0 * target.number))
where host_target is null;

alter table target
    add check ((target_code is null) = (host_target is not null));
