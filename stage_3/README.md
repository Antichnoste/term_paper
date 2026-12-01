# Ручной запуск на helios

## 1. В WSL — собрать и загрузить JAR

```bash
cd /mnt/c/Users/anti/Desktop/IS/Term_paper/stage_3
./gradlew deployHelios
```

## 2. В WSL — открыть SSH и пробросить порт Swagger

```bash
ssh -p 2222 -L 127.0.0.1:8080:127.0.0.1:46113 \
  -o ExitOnForwardFailure=yes -o ServerAliveInterval=30 s466113@se.ifmo.ru
```

## 3. На helios — запустить приложение

```sh
unset SPRING_DATASOURCE_PASSWORD
PATHOLOGIC_DB_PASSWORD="$(cat "$HOME/.config/pathologic/db-password")" \
  /usr/local/openjdk17/bin/java -Xms64m -Xmx384m -Xss512k \
  -XX:MaxMetaspaceSize=192m -XX:ReservedCodeCacheSize=64m \
  -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8 \
  -jar "$HOME/pathologic_stage3_jwt/pathologic-stage3.jar"
```

## 4. После `Started PathologicApplication` — открыть Swagger

[http://127.0.0.1:8080/swagger-ui.html](http://127.0.0.1:8080/swagger-ui.html)

## 5. На helios — остановить приложение и закрыть SSH

Нажать `Ctrl+C`, затем выполнить:

```sh
exit
```
