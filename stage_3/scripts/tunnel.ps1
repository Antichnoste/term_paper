param([Parameter(Mandatory)][string]$Login, [int]$Port = 46113)
ssh -p 2222 -N -L "127.0.0.1:8080:127.0.0.1:$Port" -o ExitOnForwardFailure=yes -o ServerAliveInterval=30 "$Login@se.ifmo.ru"
