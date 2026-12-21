-- The whole schema. Until the first deployment (#23) this file is edited in place;
-- after it, changes only come as new migrations (ADR 0002).

-- An account is a Google account that has logged in (R7), known by Google's id
-- for it. Its email and name are refreshed at each login and only shown.
create table account (
    id         uuid primary key,
    google_sub text not null unique,
    email      text not null,
    name       text not null
);

-- A competition is held on a date, and whoever creates it is its organizer (R30).
create table competition (
    id           uuid primary key,
    name         text not null,
    date         date not null,
    organizer_id uuid not null references account (id)
);

-- A competition has targets numbered 1 to n (R29). A target with a single archer
-- can have a host target, the neighbouring target whose phones score them (R25).
-- A target that isn't hosted has a target code, which a phone joins with (R5, R25).
-- Codes are unique among targets of competitions that aren't finished. No competition
-- can be finished yet, so for now they are unique among all targets.
create table target (
    id             uuid primary key,
    competition_id uuid not null references competition (id),
    number         int not null check (number between 1 and 50),
    host_target    int,
    target_code    text unique check (target_code ~ '^[2-9A-HJKMNP-Z]{6}$'),
    unique (competition_id, number),
    foreign key (competition_id, host_target) references target (competition_id, number),
    check ((target_code is null) = (host_target is not null))
);

-- Names sort in Norwegian order, ignoring case: Æ, Ø and Å come after Z, and two
-- names that differ only in case are equal, so the membership number decides (R28).
-- Accents still count.
create collation nb_no_ignore_case (provider = icu, locale = 'nb-NO-u-ks-level2', deterministic = false);

-- An archer belongs to one competition. The membership number is text, so a
-- leading 0 is kept, and it is registered only once in a competition (R28).
-- An archer's assignment is a target and a position A to D, or neither (R25).
-- The foreign key keeps a target with archers from being removed (R29).
create table archer (
    id                uuid primary key,
    competition_id    uuid not null references competition (id),
    name              text collate nb_no_ignore_case not null,
    bow_type          text not null,
    membership_number text not null,
    target            int,
    position          text check (position in ('A', 'B', 'C', 'D')),
    unique (competition_id, membership_number),
    check ((target is null) = (position is null)),
    foreign key (competition_id, target) references target (competition_id, number),
    unique (competition_id, target, position)
);
