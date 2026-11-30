#!/bin/sh
# SSH переносит локальные HTTP-запросы к приложению, которое работает на helios.
exec ssh -p 2222 -N \
    -L 127.0.0.1:8080:127.0.0.1:46113 \
    -L 127.0.0.1:8081:127.0.0.1:46114 \
    -o ExitOnForwardFailure=yes -o ServerAliveInterval=30 s466113@se.ifmo.ru
