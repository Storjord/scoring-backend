-- Names sort in Norwegian order, ignoring case: Æ, Ø and Å come after Z, and two
-- names that differ only in case are equal, so the membership number decides (R28).
-- V3's collation still let case break a tie. Accents still count.
create collation nb_no_ignore_case (provider = icu, locale = 'nb-NO-u-ks-level2', deterministic = false);

alter table archer alter column name type text collate nb_no_ignore_case;
