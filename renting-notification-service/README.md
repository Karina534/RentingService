# Notification Service

## Назначение

`renting-notification-service` — фоновый Spring Boot worker. Он читает email-события из Kafka и 
отправляет письма через SMTP. В локальном Compose SMTP принимает MailHog.

## Реализованная логика

- Подписка на `email-notifications` в группе `notification-service`.
- Получение адреса получателя по его user ID через внутренний endpoint user-service с заголовком `X-Internal-Service-Token`.
- Русские письма подтверждения email, создания/принятия/отмены/завершения бронирования.
- Дедупликация событий по `eventId` в `notification_inbox` и повторная обработка ошибок Kafka/SMTP.
- Единственный путь отправки почты — этот consumer. User-service и booking-service сами через SMTP не отправляют.

В Compose письма видны в MailHog: `http://localhost:8025`. SMTP внутри Docker-сети 
доступен как `mailhog:1025`. Сервис не имеет публичного HTTP API.

Kafka доступна приложениям внутри Compose по `kafka:9092`. Для локального Kafka-плагина в IntelliJ IDEA задайте bootstrap server `127.0.0.1:9092`; внешний listener объявляет именно этот адрес, а порт привязан только к loopback интерфейсу компьютера.

Письмо подтверждения содержит токен и инструкцию к `POST /api/v1/users/email/confirm`. 
Токены и тела писем не выводятся в логи. Повторная доставка одного event ID пропускается. 
SMTP не гарантирует устранение дубля при неопределённом ответе после фактического принятия письма.
