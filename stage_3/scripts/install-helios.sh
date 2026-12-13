#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
psql -X -h pg -U "${PATHOLOGIC_DB_USER:-$(id -un)}" -d studs -v ON_ERROR_STOP=1 <<'SQL'
SET search_path TO :"USER";
\i sql/helios/install.sql
SELECT * FROM pathologic_public_map ORDER BY district_id;
SQL
