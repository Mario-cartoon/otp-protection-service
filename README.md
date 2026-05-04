# OTP Protection Service

Java-сервис для регистрации пользователей, генерации и проверки OTP-кодов, а также администрирования пользователей и конфигурации OTP.

## Что умеет сервис

- регистрировать пользователей;
- логинить пользователей и выдавать токен с ограниченным временем жизни;
- различать обычных пользователей и администратора через `is_admin`;
- создавать OTP-коды для операции или ее идентификатора;
- отправлять коды через файл, SMS через SMPP и email через SMTP;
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
- JDBC-драйвер PostgreSQL;
- `org.eclipse.angus:angus-mail`;
- `org.jsmpp:jsmpp`.

В проекте используются зависимости `org.postgresql:postgresql`, `org.eclipse.angus:angus-mail` и `org.jsmpp:jsmpp`, а при запуске через `scripts/run.sh` нужные jar-файлы также скачиваются в `lib/`, если их там нет.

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
- `SMS` - отправка через SMPP. Для локальной проверки можно использовать SMPPsim или другой совместимый эмулятор;
- `EMAIL` - отправка через SMTP. Для локальной проверки можно использовать mailhog, smtp4dev или любой доступный SMTP-сервис.

### Использование эмуляторов

#### Email

Для проверки email-канала удобно использовать `MailHog` или `smtp4dev`.

Пример запуска `MailHog` через Docker:

```bash
docker run --rm -p 1025:1025 -p 8025:8025 mailhog/mailhog
```

После этого:

- SMTP-сервер будет доступен на `localhost:1025`;
- веб-интерфейс будет доступен на `http://localhost:8025`.

Пример запуска `smtp4dev` через Docker:

```bash
docker run --rm -p 3000:80 -p 2525:25 rnwood/smtp4dev
```

После этого:

- SMTP-сервер обычно доступен на `localhost:2525`;
- веб-интерфейс будет доступен на `http://localhost:3000`.

Для такого запуска можно создать локальный [email.properties](/Users/mario/Documents/New project/src/main/resources/email.properties) рядом с проектом и указать:

```properties
email.username=
email.password=
email.from=no-reply@example.com
mail.smtp.host=localhost
mail.smtp.port=1025
mail.smtp.auth=false
mail.smtp.starttls.enable=false
mail.smtp.ssl.enable=false
```

#### SMS

Для проверки SMS-канала используйте `SMPPsim` или другой совместимый SMPP-эмулятор.

После запуска эмулятора проверьте:

- хост и порт SMPP;
- `system_id`;
- `password`;
- `source_addr`.

Пример локального `sms.properties`:

```properties
smpp.host=localhost
smpp.port=2775
smpp.system_id=smppclient1
smpp.password=password
smpp.system_type=OTP
smpp.source_addr=OTPService
```

Если эмулятор настроен правильно, отправленный OTP-код будет виден в его логах или в интерфейсе просмотра сообщений.

### Конфигурация доставки

В проекте уже добавлены шаблоны конфигурации:

- `src/main/resources/sms.properties`;
- `src/main/resources/email.properties`.

При необходимости можно создать локальные файлы `sms.properties` и `email.properties` рядом с запуском, чтобы переопределить значения из ресурсов.

Пример для SMS-эмулятора:

```properties
smpp.host=localhost
smpp.port=2775
smpp.system_id=smppclient1
smpp.password=password
smpp.system_type=OTP
smpp.source_addr=OTPService
```

Пример для SMTP:

```properties
email.username=your_email@example.com
email.password=your_password
email.from=your_email@example.com
mail.smtp.host=smtp.example.com
mail.smtp.port=587
mail.smtp.auth=true
mail.smtp.starttls.enable=true
mail.smtp.ssl.enable=false
```

### Примеры кода для интеграции

Ниже приведены примеры, которые соответствуют логике проекта и показывают, как устроены SMTP и SMPP-каналы.

Пример загрузки конфигурации email:

```java
private Properties loadConfig() {
   try {
       Properties props = new Properties();
       props.load(EmailNotificationService.class.getClassLoader()
               .getResourceAsStream("email.properties"));
       return props;
   } catch (Exception e) {
       throw new RuntimeException("Failed to load email configuration", e);
   }
}
```

Пример конструктора email-сервиса с `PasswordAuthentication`:

```java
public EmailNotificationService() {
   Properties config = loadConfig();
   this.username = config.getProperty("email.username");
   this.password = config.getProperty("email.password");
   this.fromEmail = config.getProperty("email.from");
   this.session = Session.getInstance(config, new Authenticator() {
       protected PasswordAuthentication getPasswordAuthentication() {
           return new PasswordAuthentication(username, password);
       }
   });
}
```

Пример отправки кода по email:

```java
public void sendCode(String toEmail, String code) {
   try {
       Message message = new MimeMessage(session);
       message.setFrom(new InternetAddress(fromEmail));
       message.setRecipient(Message.RecipientType.TO, new InternetAddress(toEmail));
       message.setSubject("Your OTP Code");
       message.setText("Your verification code is: " + code);

       Transport.send(message);
   } catch (MessagingException e) {
       throw new RuntimeException("Failed to send email", e);
   }
}
```

Пример загрузки конфигурации SMS:

```properties
smpp.host=localhost
smpp.port=2775
smpp.system_id=smppclient1
smpp.password=password
smpp.system_type=OTP
smpp.source_addr=OTPService
```

Пример отправки SMS через SMPP:

```java
public void sendCode(String destination, String code) {
   SMPPSession session = new SMPPSession();

   try {
       BindParameter bindParameter = new BindParameter(
               BindType.BIND_TX,
               systemId,
               password,
               systemType,
               TypeOfNumber.UNKNOWN,
               NumberingPlanIndicator.UNKNOWN,
               sourceAddress
       );

       session.connectAndBind(host, port, bindParameter);

       session.submitShortMessage(
               systemType,
               TypeOfNumber.UNKNOWN,
               NumberingPlanIndicator.UNKNOWN,
               sourceAddress,
               TypeOfNumber.UNKNOWN,
               NumberingPlanIndicator.UNKNOWN,
               destination,
               new ESMClass(),
               (byte) 0,
               (byte) 1,
               null,
               null,
               new RegisteredDelivery(SMSCDeliveryReceipt.DEFAULT),
               (byte) 0,
               new GeneralDataCoding(Alphabet.ALPHA_DEFAULT),
               (byte) 0,
               ("Your code: " + code).getBytes(StandardCharsets.UTF_8)
       );

       logSuccess();
   } catch (Exception e) {
       handleError(e.getMessage(), e);
   } finally {
       session.unbindAndClose();
   }
}
```

## Ход работы

### Быстрая проверка сборки

```bash
./scripts/build.sh
```

Эта команда компилирует Java-код и копирует ресурсы в `build/classes`.

В репозитории пока нет отдельного набора автоматических тестов, поэтому основной способ проверки здесь - сборка + ручной smoke-test.

### Как протестировать код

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
