\set ON_ERROR_STOP on
BEGIN;
\ir 01_tables.sql
\ir 02_triggers.sql
\ir 03_functions.sql
\ir 04_indexes.sql
\ir 05_seed.sql
\ir districts.sql
COMMIT;
