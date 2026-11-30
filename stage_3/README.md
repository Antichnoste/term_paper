# Pathologic — этап 3

Реализованы уровень хранения и бизнес-логика для UC-0–UC-9. REST API служит для демонстрации на этом этапе. Пользовательский интерфейс относится к этапу 4.

Приложение и PostgreSQL работают на helios. С локальной машины отправляются HTTP-запросы через SSH-туннель.

## Состав

- `src/main/java/ru/itmo/pathologic`: `controller`, `service`, `repository`, `entity`, `dto`, `config`.
- `sql/*.sql`: исходные SQL второго этапа с логическими именами.
- `sql/helios/*.sql`: установка в `studs`, схема `s466113`, имена объектов `pathologic_*`.
- `docs/class-architecture.svg` и `.png`: диаграмма общей архитектуры классов. Редактируемый исходник — SVG, генератор — `scripts/build_class_diagram.py`.
- `docs/api-verification.json`, `docs/database-verification.json`, `docs/helios-build.log`: результаты проверки.
- `Pathologic_stages_1_2_3.docx`: продолжение отчёта второго этапа.
- `pathologic-stage3.jar`: исполняемый JAR, собранный на helios.

## Сборка на helios

Проверено: FreeBSD 14.5-STABLE, OpenJDK 17.0.12, Gradle 8.6, PostgreSQL 18.3. Версия Spring Boot — 3.5.16. В проект включён Gradle Wrapper 8.14.3 с SHA-256 дистрибутива и `gradle.lockfile` с зафиксированными зависимостями.

Передайте архив исходников на сервер и распакуйте в отдельный каталог, например `/home/studs/s466113/pathologic_stage3`. Затем:

```sh
cd ~/pathologic_stage3
export JAVA_HOME=/usr/local/openjdk17
export GRADLE_OPTS='-Xms32m -Xmx256m -XX:ActiveProcessorCount=2'
gradle bootJar --no-daemon --max-workers=2 \
  '-Dorg.gradle.jvmargs=-Xms32m -Xmx384m -XX:MaxMetaspaceSize=192m -XX:ActiveProcessorCount=2'
```

На сервере уже установлен Gradle 8.6; именно им собран приложенный JAR. Альтернатива — `sh gradlew bootJar` с теми же параметрами памяти и Java 17. Wrapper скачивает свой дистрибутив при первом запуске. Результат сборки: `build/libs/pathologic-stage3.jar`.

## База данных

На аккаунте `s466113` уже находится другой проект, в том числе таблица `app_user`. Прав на создание новой схемы нет. Поэтому курсовая использует **схему `s466113` и префикс `pathologic_`**. Прежние `app_user`, `car`, `coordinates`, `human_being`, `import_history` не используются приложением.

Например, логическая `app_user` соответствует физической `s466113.pathologic_app_user`, а `change_quarantine` — `s466113.pathologic_change_quarantine`. Полное соответствие — `docs/physical-names.json`. Значения статусов и видов рейсов сохраняются: `district`, `station`, `abattoir` и т. д.

**На текущем аккаунте установка уже выполнена.** Для первой установки на пустое пространство имён `pathologic_*`:

```sh
sh scripts/install-helios.sh
```

Скрипт запрашивает пароль PostgreSQL без записи в файл, устанавливает таблицы, триггеры, операции и демонстрационные данные одной транзакцией, затем запускает 56 SQL-проверок. Повторная установка поверх существующих таблиц завершится ошибкой; это не миграционный скрипт.

Для независимой проверки свежей установки после изменения рабочих данных:

```sh
psql -X -W -h pg -U s466113 -d studs -v ON_ERROR_STOP=1 \
  -f sql/helios/verify_fresh.sql
```

Она создаёт объекты `pathologic_verify_*` в одной транзакции, выполняет исходные 56 проверок и делает `ROLLBACK`. Постоянные данные проекта и другого приложения сохраняются. Обычный `06_test.sql` предполагает исходный набор демонстрационных данных и после REST-демонстрации отдельно не запускается.

`sql/helios/drop_objects.sql` удаляет только объекты курсовой с префиксом; для работы этапа он не нужен. Исходные `sql/create_database.sql`, `drop_database.sql`, `drop_objects.sql` относятся к отдельной установке второго этапа и **не предназначены для общей схемы helios**.

## Запуск и остановка

```sh
cd ~/pathologic_stage3
sh scripts/start-helios.sh
tail -n 60 logs/application.log
```

Скрипт запросит пароль PostgreSQL. Он передаётся процессу через окружение и не сохраняется в проекте. Приложение слушает `127.0.0.1:46113`. JDBC URL по умолчанию: `jdbc:postgresql://pg:5432/studs?currentSchema=s466113`, пользователь `s466113`. Hibernate проверяет существующую схему (`ddl-auto=validate`), пул содержит до пяти соединений.

При запуске заданы ограничения JVM для helios: heap 64–384 МБ, metaspace до 192 МБ, два доступных процессора. PID — `application.pid`, журнал — `logs/application.log`.

```sh
sh scripts/stop-helios.sh
```

Остановка проверяет, что PID принадлежит именно `pathologic-stage3.jar`.

## Демонстрационные аккаунты

На развёрнутом экземпляре настроены пять учебных аккаунтов с общим паролем `Pathologic-demo-2026!`:

| Логин | Роль |
|---|---|
| `coordinator` | Координатор |
| `doctor` | Врач |
| `keeper` | Кладовщик (`storekeeper`) |
| `courier` | Курьер |
| `resident` | Житель |

Начальное заполнение SQL содержит заглушки хешей. На новой установке один раз запустите инициализацию учебных паролей:

```sh
export PATHOLOGIC_DEMO_BOOTSTRAP=true
printf 'Пароль учебных аккаунтов: '
stty -echo
IFS= read -r PATHOLOGIC_DEMO_PASSWORD
stty echo
printf '\n'
export PATHOLOGIC_DEMO_PASSWORD
sh scripts/start-helios.sh
unset PATHOLOGIC_DEMO_PASSWORD PATHOLOGIC_DEMO_BOOTSTRAP
```

Выберите пароль длиной не менее 10 символов и не более 72 байт UTF-8. Инициализация меняет хеши только пяти перечисленных аккаунтов и проверяет их роли; обычный запуск её не включает. Для повторной демонстрации можно использовать уже настроенные аккаунты без повторной инициализации.

Регистрация через API всегда создаёт жителя. Роль, автор действия и назначения сотрудникам задаются сервером. Пароли хешируются BCrypt, хеши в ответы API не попадают.

## SSH-туннель с локальной машины

В отдельном PowerShell:

```powershell
ssh -p 2222 -N `
  -L 127.0.0.1:8080:127.0.0.1:46113 `
  -L 127.0.0.1:8081:127.0.0.1:46114 `
  -o ExitOnForwardFailure=yes `
  -o ServerAliveInterval=30 `
  s466113@se.ifmo.ru
```

Либо `./scripts/tunnel.ps1`; для Bash — `sh scripts/tunnel.sh`. Не создавайте второй туннель на уже занятый локальный порт. Порт `8081 → 46114` оставлен в соответствии с пользовательской командой, приложение этапа 3 использует только `8080 → 46113`.

Публичный запрос: `http://127.0.0.1:8080/api/public/map`. На `/` HTML-страница не предусмотрена.

## Вход и запросы в PowerShell

Аутентификация использует HTTP-сессию (`JSESSIONID`) и CSRF-токен. Логин отправляется как `application/x-www-form-urlencoded`; предметные команды — JSON. После входа получите новый токен.

```powershell
$base = 'http://127.0.0.1:8080'
$csrf = Invoke-RestMethod "$base/api/auth/csrf" -SessionVariable apiSession
$headers = @{ $csrf.headerName = $csrf.token }
Invoke-RestMethod "$base/api/auth/login" -Method Post -WebSession $apiSession `
  -Headers $headers -ContentType 'application/x-www-form-urlencoded' `
  -Body @{ login='doctor'; password='Pathologic-demo-2026!' }
$csrf = Invoke-RestMethod "$base/api/auth/csrf" -WebSession $apiSession
$headers = @{ $csrf.headerName = $csrf.token }
Invoke-RestMethod "$base/api/me" -WebSession $apiSession

$body = @{districtId=3; state='safe'; recommendation='clear'; reason='Осмотр района'} | ConvertTo-Json
Invoke-RestMethod "$base/api/quarantine/assessments" -Method Post `
  -WebSession $apiSession -Headers $headers -ContentType 'application/json; charset=utf-8' `
  -Body ([System.Text.Encoding]::UTF8.GetBytes($body))
```

Без входа доступны карта, список районов, получение CSRF-токена, регистрация и вход. Изменяющие запросы, в том числе регистрация и выход, требуют CSRF-токен. Ответы: `400` — неверная команда, `401` — нужен вход, `403` — недостаточно прав или неверный CSRF, `404` — запись не найдена, `409` — конфликт состояния или ограничение БД. SQL и стек исключения в HTTP-ответ не включаются.

## Проверка API с локальной машины

Нужен Python 3, дополнительных Python-пакетов не требуется:

```powershell
python scripts/api_smoke.py --base-url http://127.0.0.1:8080
```

Скрипт создаёт отдельные сессии ролей, проходит UC-0–UC-9, проверяет доступ, смену состояний, уведомления, все шесть операций PL/pgSQL, откат многопозиционной выдачи и конкурентную выдачу из общего запаса. Приложение и БД при этом исполняются на helios. В выполненной проверке использован отдельный служебный туннель `18080 → 46113`; для пользователя штатный адрес — `8080`.

Результат: **159 HTTP-запросов, 219 успешных проверок**, при конкурентном списании — `200` и `409`. Подробности — `docs/api-verification.json`. Прогон оставляет помеченные `API` учебные записи и аудит. Повторный запуск создаёт новый набор с уникальными именами; история операций сохраняется.

Для другого учебного пароля задайте `PATHOLOGIC_DEMO_PASSWORD` в окружении клиента перед запуском скрипта. Личные пароли SSH и PostgreSQL в исходники, отчёт и архив не включены.

## Транзакции и модель

20 JPA-сущностей соответствуют таблицам второго этапа. `RequestItemId` и `TripItemId` реализуют составные ключи. FK — обычные `Integer`, новые PK выдаёт PostgreSQL. Время создания/обновления загружается из БД. `PathologicNamingStrategy` добавляет префикс к таблицам, не меняя имена столбцов.

Сервисы задают границу `@Transactional`, проверяют роль, владельца записи и допустимый переход. JPA и `JdbcTemplate` используют один `DataSource` и `JpaTransactionManager`. Перед критической операцией выполняется `EntityManager.flush()`, после неё — `clear()`, чтобы последующее чтение не возвращало устаревшее состояние. Сохранение обычных записей использует `saveAndFlush()` и `refresh()`.

| Метод `CriticalOperations` | Вызов PostgreSQL |
|---|---|
| `changeQuarantine` | `SELECT pathologic_change_quarantine(...)` |
| `dispatchDelivery` | `CALL pathologic_dispatch_delivery(...)` |
| `finishTrip` | `CALL pathologic_finish_trip(...)` |
| `receiveResource` | `SELECT pathologic_receive_resource(...)` |
| `finishExpedition` | `CALL pathologic_finish_expedition(...)` |
| `completeRelocation` | `CALL pathologic_complete_relocation(...)` |

Эти алгоритмы сохраняются в PL/pgSQL. Java не вычисляет и не проводит складские движения, не заменяет SQL-алгоритм переселения или версионирования карантина. Для `text[]` при завершении экспедиции используется `Connection.createArrayOf`, в том числе для пустого массива.

Подробный перечень маршрутов и переходов — `docs/API.md`.
