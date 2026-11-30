#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
test -f application.pid || {
    echo 'PID-файл отсутствует'
    exit 0
}
pid=$(cat application.pid)
case "$pid" in
    '' | *[!0-9]*)
        echo 'Некорректный PID'
        exit 1
        ;;
esac
# Без -ww длинная команда Java обрезается до ширины терминала и имя JAR теряется.
command=$(ps -ww -p "$pid" -o command= 2>/dev/null || true)
case "$command" in
    *pathologic-stage3.jar*)
        kill "$pid"
        ;;
    '')
        echo 'Процесс уже завершен'
        ;;
    *)
        echo 'PID принадлежит другому процессу'
        exit 1
        ;;
esac
# SIGTERM запускает корректное завершение Spring; ждем его перед удалением PID-файла.
attempt=0
while kill -0 "$pid" 2>/dev/null; do
    if [ "$attempt" -ge 30 ]; then
        echo 'Сигнал остановки отправлен, но процесс еще работает. PID-файл сохранен.'
        exit 1
    fi
    sleep 1
    attempt=$((attempt + 1))
done
rm -f application.pid
echo 'Приложение остановлено'
