# OTP Protection Service

Java-сервис для регистрации пользователей, генерации и проверки OTP-кодов, а также администрирования пользователей и конфигурации OTP.

## Что умеет сервис

- регистрировать пользователей;
- логинить пользователей и выдавать токен с ограниченным временем жизни;
- различать обычных пользователей и администратора через `is_admin`;
- создавать OTP-коды для операции или ее идентификатора;
- отправлять коды через файл, SMS-эмулятор и email;
- валидировать OTP-коды;
- помечать просроченные коды как `EXPIRED` по расписанию;
- хранить данные в PostgreSQL 17 через JDBC;
- вести логирование через `java.util.logging`.

## Архитектура

Проект разделен на три основных слоя:

- `web` - HTTP API на `com.sun.net.httpserver`;
- `service` - бизнес-логика;
- `dao` - работа с базой данных через JDBC.

Полезные модули по пакетам:

- `src/main/java/com/promoit/otp/web` - обработчики HTTP-запросов и документация API;
- `src/main/java/com/promoit/otp/service` - регистрация, OTP, админские операции, планировщик очистки;
- `src/main/java/com/promoit/otp/dao` - запросы к PostgreSQL;
- `src/main/java/com/promoit/otp/db` - подключение и инициализация базы;
- `src/main/java/com/promoit/otp/domain` - доменные модели;
- `src/main/java/com/promoit/otp/security` - токены и хеширование;
- `src/main/java/com/promoit/otp/delivery` - каналы доставки OTP;
- `src/main/java/com/promoit/otp/util` - утилиты для JSON и строк.

## Требования

- Java 17;
- PostgreSQL 17;
- Gradle;
- JDBC-драйвер PostgreSQL.

В проекте используется зависимость `org.postgresql:postgresql`, а при запуске через `scripts/run.sh` драйвер также может быть скачан в `lib/`, если его там нет.

## Настройка базы данных

База создается через PostgreSQL 17. Схема находится в [src/main/resources/schema.sql](/Users/mario/Documents/New project/src/main/resources/schema.sql).

В базе есть три основные сущности:

- `users` - логин, хеш пароля, `is_admin`, дата создания;
- `otp_config` - единая конфигурация OTP;
- `otp_codes` - OTP-коды и их статус.

Статусы OTP:

- `ACTIVE`;
- `EXPIRED`;
- `USED`.

### Локальный запуск PostgreSQL

Через Docker:

```bash
docker compose up -d db
```

Контейнер поднимает PostgreSQL на порту `65432`.

Если вы запускаете сервис с параметрами из Docker Compose, используйте такие переменные:

```bash
DB_URL=jdbc:postgresql://localhost:65432/otp_service
DB_USER=otp_user
DB_PASSWORD=otp_password
```

Если хотите использовать настройки из [src/main/resources/application.properties](/Users/mario/Documents/New project/src/main/resources/application.properties), обратите внимание, что там можно переопределить значения через переменные окружения `DB_URL`, `DB_USER`, `DB_PASSWORD`.

## Как запустить сервис

1. Поднимите PostgreSQL:

```bash
docker compose up -d db
```

2. Запустите приложение:

```bash
DB_URL=jdbc:postgresql://localhost:65432/otp_service \
DB_USER=otp_user \
DB_PASSWORD=otp_password \
./scripts/run.sh
```

После старта сервис будет доступен на `http://localhost:8080`.

### Полезные адреса

- `http://localhost:8080/` - главная страница с документацией;
- `http://localhost:8080/docs` - HTML-документация;
- `http://localhost:8080/openapi.json` - OpenAPI JSON;
- `http://localhost:8080/health` - проверка состояния сервиса.

## API-эндпоинты

### Аутентификация

- `POST /api/auth/register` - регистрация пользователя;
- `POST /api/auth/login` - логин и получение токена.

Пример регистрации:

```json
{
  "login": "admin",
  "password": "adminpas",
  "is_admin": true
}
```

Пример простого пользователя:

```json
{
  "login": "user1",
  "password": "userpas",
  "is_admin": false
}
```

### Админское API

Доступно только пользователю с `is_admin = true`.

- `PUT /api/admin/otp-config` - изменить длину OTP, TTL и интервал очистки;
- `GET /api/admin/users` - получить список всех неадминистраторов;
- `DELETE /api/admin/users/{id}` - удалить пользователя и его OTP-коды.

### Пользовательское API

Доступно авторизованным пользователям.

- `POST /api/otp/generate` - сгенерировать OTP-код;
- `POST /api/otp/validate` - проверить OTP-код.

Пример генерации:

```json
{
  "operationId": "payment-123",
  "channel": "FILE",
  "destination": "user@example.com"
}
```

Пример валидации:

```json
{
  "otpId": 1,
  "code": "123456"
}
```

## Поддерживаемые сценарии

### 1. Регистрация и вход

1. Зарегистрируйте пользователя через `/api/auth/register`.
2. Войдите через `/api/auth/login`.
3. Получите токен и используйте его в заголовке:

```bash
Authorization: Bearer <token>
```

### 2. Создание администратора

1. Зарегистрируйте первого пользователя с `"is_admin": true`.
2. Второй администратор создать нельзя.
3. Админский токен нужен для вызова `/api/admin/*`.

### 3. Генерация OTP

1. Авторизуйтесь.
2. Вызовите `/api/otp/generate`.
3. Укажите канал доставки:
   - `FILE`;
   - `SMS`;
   - `EMAIL`;

### 4. Проверка OTP

1. Получите `otpId`.
2. Отправьте код на `/api/otp/validate`.
3. Если код корректный и не истек, он переводится в `USED`.

## Каналы доставки

- `FILE` - сохранение кода в файл в корне проекта, в папку `outbox/`;
- `SMS` - эмулятор SMS-отправки через файловую/текстовую имитацию;
- `EMAIL` - эмулятор email-отправки;

## Как протестировать код

### Быстрая проверка сборки

```bash
./scripts/build.sh
```

Эта команда компилирует Java-код и копирует ресурсы в `build/classes`.

В репозитории пока нет отдельного набора автоматических тестов, поэтому основной способ проверки здесь - сборка + ручной smoke-test.

### Ручной smoke-test

1. Поднимите базу и сервис.
2. Откройте `http://localhost:8080/health`.
3. Зарегистрируйте администратора.
4. Логиньтесь и проверьте, что токен возвращается.
5. Попробуйте вызвать админский эндпоинт с токеном администратора.
6. Попробуйте тот же эндпоинт с токеном обычного пользователя и убедитесь, что доступ запрещен.
7. Сгенерируйте OTP и проверьте его.

### Примеры `curl`

Регистрация:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"login":"admin","password":"adminpass","is_admin":true}'
```

Логин:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"login":"admin","password":"adminpass"}'
```

Получение списка пользователей:

```bash
curl http://localhost:8080/api/admin/users \
  -H "Authorization: Bearer <token>"
```

Генерация OTP:

```bash
curl -X POST http://localhost:8080/api/otp/generate \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"operationId":"payment-123","channel":"FILE","destination":"user@example.com"}'
```

## Подготовка к отправке на проверку

Перед отправкой проекта проверьте:

1. Сервис собирается командой `./scripts/build.sh`.
2. PostgreSQL 17 доступен и подключение к нему настроено правильно.
3. Первый администратор создается успешно, второй - нет.
4. Пользователь не имеет доступа к `/api/admin/*`.
5. OTP-код генерируется, сохраняется и валидируется.
6. Просроченные OTP-коды переводятся в `EXPIRED`.
7. Логи пишутся в `logs/otp-service.log`.
8. В репозитории есть описание проекта и документация по API.

Если вы меняете настройки запуска, не забудьте обновить переменные окружения:

- `DB_URL`;
- `DB_USER`;
- `DB_PASSWORD`;
- `TOKEN_SECRET`;
- `TOKEN_TTL_MINUTES`;

## Замечания по внешним библиотекам

Единственная внешняя библиотека в проекте - PostgreSQL JDBC Driver.

- при сборке через Gradle она подтягивается автоматически;
- при запуске через `scripts/run.sh` драйвер может быть скачан в `lib/`, если его нет локально.

## Примечания

- Если в старой базе еще была колонка `role`, при старте сервис попробует перенести данные в `is_admin`.
- Документация API доступна в браузере по `/docs` и `/openapi.json`.
