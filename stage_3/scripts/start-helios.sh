#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
export PATHOLOGIC_DB_USER="${PATHOLOGIC_DB_USER:-$(id -un)}"
mkdir -p logs
if [ -f application.pid ] && kill -0 "$(cat application.pid)" 2>/dev/null; then
    printf 'Приложение уже работает, PID %s\n' "$(cat application.pid)"
    exit 1
fi
if [ -z "${PATHOLOGIC_DB_PASSWORD+x}" ]; then
    printf 'Пароль PostgreSQL для %s: ' "$PATHOLOGIC_DB_USER"
    if [ -t 0 ]; then
        stty -echo
    fi
    IFS= read -r PATHOLOGIC_DB_PASSWORD
    if [ -t 0 ]; then
        stty echo
        printf '\n'
    fi
    export PATHOLOGIC_DB_PASSWORD
fi
export PATHOLOGIC_DB_URL="${PATHOLOGIC_DB_URL:-jdbc:postgresql://pg:5432/studs?currentSchema=$PATHOLOGIC_DB_USER}"
export PATHOLOGIC_PORT="${PATHOLOGIC_PORT:-46113}"
export PATHOLOGIC_ADDRESS=127.0.0.1
JAVA_BIN="${JAVA_BIN:-/usr/local/openjdk17/bin/java}"
JAR="${PATHOLOGIC_JAR:-build/libs/pathologic.jar}"
if [ -z "${PATHOLOGIC_JAR+x}" ] && [ ! -f "$JAR" ]; then
    JAR=pathologic.jar
fi
test -f "$JAR"
nohup "$JAVA_BIN" -Xms64m -Xmx384m -Xss512k -XX:MaxMetaspaceSize=192m \
    -XX:ReservedCodeCacheSize=64m -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8 \
    -jar "$JAR" >logs/application.log 2>&1 </dev/null &
echo $! >application.pid
printf 'Запущен PID %s, порт %s. Журнал: logs/application.log\n' "$(cat application.pid)" "$PATHOLOGIC_PORT"
