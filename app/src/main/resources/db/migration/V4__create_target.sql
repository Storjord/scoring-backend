-- A competition has targets numbered 1 to n (R29). A target with a single archer
-- can have a host target, the neighbouring target whose phones score them (R25).
create table target (
    id             uuid primary key,
    competition_id uuid not null references competition (id),
    number         int not null check (number between 1 and 50),
    host_target    int,
    unique (competition_id, number),
    foreign key (competition_id, host_target) references target (competition_id, number)
);

-- An archer's assignment is a target and a position A to D, or neither (R25).
-- The foreign key keeps a target with archers from being removed (R29).
alter table archer
    add column target   int,
    add column position text check (position in ('A', 'B', 'C', 'D')),
    add check ((target is null) = (position is null)),
    add foreign key (competition_id, target) references target (competition_id, number),
    add unique (competition_id, target, position);
