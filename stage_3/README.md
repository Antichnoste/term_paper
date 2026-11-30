# Pathologic — этап 3

Реализованы уровень хранения и бизнес-логика для UC-0–UC-9. REST API служит для демонстрации на этом этапе. Пользовательский интерфейс относится к этапу 4.

Приложение и PostgreSQL работают на helios. С локальной машины отправляются HTTP-запросы через SSH-туннель.

## Состав

- `src/main/java/ru/itmo/pathologic`: `controller`, `service`, `repository`, `entity`, `dto`, `config`.
- `sql/*.sql`: исходные SQL второго этапа с логическими именами.
- `sql/helios/*.sql`: установка в `studs`, схема `s466113`, имена объектов `pathologic_*`.
- `docs/class-architecture.svg` и `.png`: диаграмма общей архитектуры классов. Редактируемый исходник — SVG, генератор — `scripts/build_class_diagram.py`.
- `Pathologic_stages_1_2_3.docx` и диаграмма классов описывают предыдущую версию этапа.
- Исходники используют Java 17, Spring Boot, JPA, JdbcTemplate, Lombok и Swagger UI.

## Сборка на helios

Для сборки нужны Java 17 и Gradle. В проект включён Gradle Wrapper 8.14.3. Версии Lombok и модулей Spring берутся из Spring Boot 3.5.16.

Передайте архив исходников на сервер и распакуйте в отдельный каталог, например `/home/studs/s466113/pathologic_stage3`. Затем:

```sh
cd ~/pathologic_stage3
export JAVA_HOME=/usr/local/openjdk17
export GRADLE_OPTS='-Xms32m -Xmx256m -XX:ActiveProcessorCount=2'
gradle bootJar --no-daemon --max-workers=2 \
  '-Dorg.gradle.jvmargs=-Xms32m -Xmx384m -XX:MaxMetaspaceSize=192m -XX:ActiveProcessorCount=2'
```

На helios можно использовать установленный Gradle или `sh gradlew bootJar` с теми же параметрами памяти. Результат сборки будет в `build/libs/pathologic-stage3.jar`. Для JWT и Swagger нужна новая сборка.

## База данных

На аккаунте `s466113` уже находится другой проект, в том числе таблица `app_user`. Прав на создание новой схемы нет. Поэтому курсовая использует **схему `s466113` и префикс `pathologic_`**. Прежние `app_user`, `car`, `coordinates`, `human_being`, `import_history` не используются приложением.

Например, логическая `app_user` соответствует физической `s466113.pathologic_app_user`, а `change_quarantine` — `s466113.pathologic_change_quarantine`. Полное соответствие — `docs/physical-names.json`. Значения статусов и видов рейсов сохраняются: `district`, `station`, `abattoir` и т. д.

**На текущем аккаунте установка уже выполнена.** Для первой установки на пустое пространство имён `pathologic_*`:

```sh
sh scripts/install-helios.sh
```

Скрипт запрашивает пароль PostgreSQL без записи в файл, устанавливает таблицы, триггеры, операции и демонстрационные данные одной транзакцией. Повторная установка поверх существующих таблиц завершится ошибкой; это не миграционный скрипт.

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

Для демонстрации настроены пять учебных аккаунтов с общим учебным паролем.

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

## Демонстрация в Swagger

После сборки, запуска на helios и подключения SSH-туннеля откройте [Swagger UI](http://127.0.0.1:8080/swagger-ui.html).

1. Откройте `POST /api/auth/login`, нажмите **Try it out** и отправьте JSON с полями `login` и `password`.
2. Скопируйте поле `accessToken` из ответа и вставьте его через **Authorize** без префикса `Bearer`.
3. Вызовите `GET /api/me`, чтобы увидеть свой профиль и роль, затем выберите нужную ручку.

API принимает токен в заголовке `Authorization: Bearer <accessToken>`. Он действует 300 секунд с момента входа. После истечения API отвечает `401`. Очистите старый токен через **Logout** в окне **Authorize** и войдите заново. Кнопка **Logout** удаляет токен из Swagger. Сервер перестаёт принимать этот токен по истечении срока или при перезапуске приложения.

Список ручек и доступных ролей есть в [описании API](docs/API.md).

## Транзакции и модель

20 JPA-сущностей соответствуют таблицам второго этапа. Lombok генерирует их конструкторы, геттеры и сеттеры. `RequestItemId` и `TripItemId` реализуют составные ключи. FK — обычные `Integer`, новые PK выдаёт PostgreSQL. Время создания/обновления загружается из БД. `PathologicNamingStrategy` добавляет префикс к таблицам, не меняя имена столбцов.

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
