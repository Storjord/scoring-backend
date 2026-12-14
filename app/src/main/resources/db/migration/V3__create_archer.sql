-- An archer belongs to one competition. The membership number is text, so a
-- leading 0 is kept, and it is registered only once in a competition (R28).
-- Names sort in Norwegian order, ignoring case: Æ, Ø and Å come after Z (R28).
create table archer (
    id                uuid primary key,
    competition_id    uuid not null references competition (id),
    name              text collate "nb-NO-x-icu" not null,
    bow_type          text not null,
    membership_number text not null,
    unique (competition_id, membership_number)
);
