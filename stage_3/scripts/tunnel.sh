#!/bin/sh
set -eu
exec ssh -p 2222 -N -L 127.0.0.1:8080:127.0.0.1:"${PATHOLOGIC_PORT:-46113}" \
    -o ExitOnForwardFailure=yes -o ServerAliveInterval=30 "${1:?Укажите логин helios}@se.ifmo.ru"
