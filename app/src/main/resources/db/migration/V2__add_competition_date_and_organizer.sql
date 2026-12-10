-- A competition is held on a date, and whoever creates it is its organizer (R30).
-- The organizer is an account's username. Accounts get a table in #27.
-- No competitions exist yet outside tests, so the columns need no default.
alter table competition
    add column date      date not null,
    add column organizer text not null;
