#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
if [ -z "${PGPASSWORD+x}" ]; then
    printf 'Пароль PostgreSQL для s466113: '
    if [ -t 0 ]; then
        stty -echo
    fi
    IFS= read -r PGPASSWORD
    if [ -t 0 ]; then
        stty echo
        printf '\n'
    fi
    export PGPASSWORD
fi
# Установка использует отдельные имена объектов в существующей схеме аккаунта.
psql -X -w -h pg -U s466113 -d studs -v ON_ERROR_STOP=1 <<'SQL'
SET search_path TO s466113, public;
\i sql/helios/install.sql
SELECT current_schema() AS schema, count(*) AS tables FROM information_schema.tables
WHERE table_schema=current_schema() AND table_type='BASE TABLE' AND table_name LIKE 'pathologic\_%' ESCAPE '\';
SQL
