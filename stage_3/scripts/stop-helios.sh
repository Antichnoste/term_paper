#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
test -f application.pid || { echo 'PID-файл отсутствует'; exit 0; }
pid=$(cat application.pid)
case "$pid" in ''|*[!0-9]*) echo 'Некорректный PID'; exit 1;; esac
command=$(ps -p "$pid" -o command= 2>/dev/null || true)
case "$command" in *pathologic-stage3.jar*) kill "$pid";; '') echo 'Процесс уже завершен';; *) echo 'PID принадлежит другому процессу'; exit 1;; esac
rm -f application.pid
echo 'Приложение остановлено'
