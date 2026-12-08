# Архитектура и контракты RentingService

RentingService связывает владельцев жилья и гостей. Для посуточного жилья гость создаёт бронирование и оплачивает его 
через учебный платёжный шлюз. Для долгосрочного жилья он отправляет заявку. Для обсуждения деталей пользователи могут 
общаться в чате объявления.

## Компоненты и данные

Клиент обращается к nginx через локальный `http://localhost:8080` или через публичный HTTP-адрес стенда. 
Все приложения используют общую PostgreSQL с PostGIS в базе `renting_service`. В таблице указано, за какие данные 
отвечает каждый сервис. Часть связей между областями закреплена внешними ключами.

| Компонент | Порт приложения | Ответственность и данные |
|---|---:|---|
| `user-service` | 8085 | Учётные записи, JWT-сессии, подтверждение email, профиль. Таблицы `users`, `refresh_tokens`, `email_verification_tokens`. |
| `listing-service` | 8082 | Объявления, цены, фотографии по URL, геопоиск. Таблицы `listings`, `listing_daily`, `listing_monthly`, `listing_photos`. |
| `booking-service` | 8083 | Посуточные бронирования, оплаты через mock gateway, чеки. Таблицы `bookings`, `payments`. |
| `communication-service` | 8084 | Заявки на длительную аренду и чаты по объявлениям. Таблицы `rents`, `chats`, `messages`. |
| `notification-service` | 8086 | Читает Kafka, запрашивает адрес получателя, отправляет письмо через SMTP. Использует `notification_inbox` для дедупликации. HTTP-порт используется для проверок здоровья и метрик. |
| `renting-db-migrator` | — | Применяет SQL-миграции Flyway к общей БД. В Kubernetes запускается отдельной задачей перед приложениями. |

`user-service` и `booking-service` записывают события в общую таблицу `notification_outbox`. 
Локально PostgreSQL работает в Compose, в облаке используется приватный Managed PostgreSQL. 
Также в проекте используются Kafka, MailHog, Prometheus для сбора метрик приложений, Alloy для передачи логов в Loki, 
Grafana для показа данных мониторинга.

### Связи сервисов

```mermaid
flowchart LR
    client["Клиент API"] --> nginx["nginx"]
    nginx --> user["user-service"]
    nginx --> listing["listing-service"]
    nginx --> booking["booking-service"]
    nginx --> communication["communication-service"]
    booking --> listing
    communication --> listing
    user --> listing
    user --> booking
    user --> communication
    user --> postgres[("PostgreSQL / PostGIS")]
    listing --> postgres
    booking --> postgres
    communication --> postgres
    user -->|Публикует события| kafka["Kafka"]
    booking -->|Публикует события| kafka
    kafka -->|email-notifications| notification["notification-service"]
    notification --> postgres
    notification -->|Запрашивает email| user
    notification -->|SMTP| mailhog["MailHog"]
```

### C4 Component для `booking-service`

Диаграмма раскрывает компоненты сервиса бронирований. Внутри рамки показаны HTTP-контроллеры, бизнес-логика, репозитории и обработка событий. Стрелки показывают, как сервис обращается к объявлениям и PostgreSQL и публикует события в Kafka.

![C4 Component для booking-service](img/rentingservice-c4-component.png)

### ERD базы данных

Диаграмма показывает 14 таблиц общей базы PostgreSQL и 16 внешних ключей. На ней видны связи пользователей с объявлениями, бронированиями и чатами. Таблицы уведомлений используют общий идентификатор `event_id` без внешнего ключа между ними.

![ERD базы данных RentingService](img/rentingservice-erd.png)

## Публичные HTTP-контракты

JWT передаётся как `Authorization: Bearer <accessToken>` в заголовке. В проекте также есть открытые запросы, которые не 
требуют access token, запрос при этом может принимать пароль, refresh token или токен подтверждения. 
В таблице в столбце Ответ описывается успешный ответ на определенный путь. Бизнес-ошибки и ошибки авторизации
в данном разделе не описываются, они будут описаны после таблиц.

### Пользователи и авторизация

| Метод и путь | Доступ | Тело                                      | Ответ |
|---|---|-------------------------------------------|---|
| `POST /api/v1/auth/register` | Открытый | `RegisterRequest`                         | `201 RegisterResponse`, письмо отправляется асинхронно |
| `POST /api/v1/auth/login` | Открытый | `LoginRequest`                            | `200 TokensResponse` с access и refresh токенами |
| `POST /api/v1/auth/refresh` | Открытый | `RefreshRequest`                          | `200 TokensResponse`, использованный refresh token отзывается |
| `POST /api/v1/auth/logout` | JWT | `LogoutRequest` с refresh token           | `204`, refresh token отзывается |
| `POST /api/v1/users/email/confirm` | Открытый | `EmailConfirmRequest` с токеном из письма | `204` |
| `GET /api/v1/users/me` | JWT | —                                         | `200 UserMeResponse` |
| `GET /api/v1/users/me/profile` | JWT | —                                         | `200 UserProfileResponse` с объявлениями, бронированиями и заявками |
| `PATCH /api/v1/users/me` | JWT | `UpdateMeRequest`                         | `200 UserMeResponse` |
| `POST /api/v1/users/me/email/verify` | JWT | —                                         | `204`, неподтверждённому пользователю ставится в очередь новое письмо |

### Объявления

| Метод и путь | Доступ | Вход | Ответ |
|---|---|---|---|
| `POST /api/v1/listings` | JWT | `CreateListingRequest` | `201 ListingResponse` |
| `GET /api/v1/listings` | Открытый | `rentMode`, `houseType`, `priceMin`, `priceMax`, `lat`, `lng`, `radiusKm`, `startDate`, `endDate`, пагинация | `200 PageResponse<ListingResponse>` |
| `GET /api/v1/listings/{listingId}` | Открытый | `listingId` | `200 ListingDetailsResponse` |
| `PATCH /api/v1/listings/{listingId}` | JWT владельца | `listingId`, `UpdateListingRequest` | `200 ListingResponse` |
| `POST /api/v1/listings/{listingId}/activate` | JWT владельца | `listingId` | `204` |
| `POST /api/v1/listings/{listingId}/deactivate` | JWT владельца | `listingId` | `204` |
| `POST /api/v1/listings/{listingId}/photos` | JWT владельца | `listingId`, `AddPhotoRequest` | `201 PhotoResponse` |
| `GET /api/v1/listings/{listingId}/photos` | Открытый | `listingId` | `200 List<PhotoResponse>` |
| `PATCH /api/v1/listings/{listingId}/photos/{photoId}` | JWT владельца | `listingId`, `photoId`, `UpdatePhotoRequest` | `200 PhotoResponse` |
| `DELETE /api/v1/listings/{listingId}/photos/{photoId}` | JWT владельца | `listingId`, `photoId` | `204` |

### Бронирования и оплаты

| Метод и путь | Доступ | Вход | Ответ |
|---|---|---|---|
| `POST /api/v1/bookings` | JWT гостя | `CreateBookingRequest` для активного объявления `DAILY` | `201 BookingResponse` |
| `GET /api/v1/bookings` | JWT, список текущего гостя | `status`, пагинация | `200 PageResponse<BookingResponse>` |
| `GET /api/v1/bookings/{bookingId}` | JWT гостя или владельца | `bookingId` | `200 BookingResponse` |
| `POST /api/v1/bookings/{bookingId}/accept` | JWT владельца | `bookingId` | `200 BookingResponse` |
| `POST /api/v1/bookings/{bookingId}/cancel` | JWT гостя или владельца | `bookingId` | `200 BookingResponse` |
| `POST /api/v1/bookings/{bookingId}/complete` | JWT гостя или владельца | `bookingId`, бронь принята и наступил день выезда | `200 BookingResponse` |
| `POST /api/v1/bookings/{bookingId}/payments` | JWT гостя | `bookingId`, `CreatePaymentRequest`, бронь принята | `201 PaymentResponse` |
| `GET /api/v1/bookings/{bookingId}/payments` | JWT гостя или владельца | `bookingId`, `status`, пагинация | `200 PageResponse<PaymentResponse>` |
| `GET /api/v1/payments/{paymentId}` | JWT гостя или владельца | `paymentId` | `200 PaymentResponse` |
| `POST /api/v1/payments/{paymentId}/retry` | JWT гостя или владельца | `paymentId`, `PaymentRetryRequest`, предыдущая оплата не удалась или отменена | `201 PaymentResponse` |
| `GET /api/v1/payments/{paymentId}/receipt` | JWT гостя или владельца | `paymentId` успешной оплаты | `200 PaymentReceiptResponse` |

### Аренда, чаты и сообщения

| Метод и путь | Доступ | Вход | Ответ |
|---|---|---|---|
| `POST /api/v1/rents` | JWT гостя | `CreateRentRequest` для активного объявления `MONTHLY` | `201 RentResponse` |
| `GET /api/v1/rents` | JWT, список текущего гостя | `status`, пагинация | `200 PageResponse<RentResponse>` |
| `GET /api/v1/rents/{rentId}` | JWT гостя или владельца | `rentId` | `200 RentResponse` |
| `PATCH /api/v1/rents/{rentId}` | JWT владельца | `rentId`, `UpdateRentRequest` | `200 RentResponse` |
| `POST /api/v1/rents/{rentId}/close` | JWT владельца | `rentId` | `200 RentResponse` |
| `POST /api/v1/chats` | JWT, один из двух участников должен быть владельцем объявления | `CreateChatRequest` | `201 ChatResponse`, включая случай, когда чат уже существует |
| `GET /api/v1/chats` | JWT, список текущего пользователя | Пагинация | `200 PageResponse<ChatResponse>` |
| `GET /api/v1/chats/{chatId}/messages` | JWT участника | `chatId`, `page`, `size` | `200 PageResponse<MessageResponse>`, сначала новые сообщения |
| `POST /api/v1/chats/{chatId}/messages` | JWT участника | `chatId`, `SendMessageRequest` | `201 MessageResponse` |
| `DELETE /api/v1/chats/{chatId}` | JWT участника | `chatId` | `204` |

### Пагинация и ошибки

`Pageable` принимает `page`, `size` и `sort`. Страницы нумеруются с нуля, стандартный размер в перечисленных 
контроллерах - 20. Для списка сообщений передаются только `page` и `size`.

| Статус | Подтверждённые случаи |
|---|---|
| `400` | Нарушение бизнес-правила. Например, бронирование жилья типа `MONTHLY` или запрос чека для неуспешной оплаты. |
| `401` | Неверные учётные данные при входе или недействительный refresh token. |
| `403` | Действие над чужим объектом, когда требуется владелец, гость или участник чата. |
| `404` | Объект не найден. Например, объявление, бронь, оплата или токен подтверждения email. |
| `409` | Конфликт состояния. Например, email уже зарегистрирован, даты бронирований пересекаются или бронь нельзя принять в текущем статусе. |
| `422` | Нарушение ограничений DTO при валидации тела запроса. |
| `502` | `GET /api/v1/users/me/profile` не смог получить часть профиля из зависимого сервиса. |

`GlobalExceptionHandler` формирует `ErrorResponse` с полями `code`, `message`, `details`. Для ошибок валидации тела 
используется `ValidationErrorResponse` с `code`, `message` и массивом `fieldErrors` из пар `field` и `message`.

## Внутренние HTTP-контракты

Эти маршруты доступны по внутренним адресам сервисов, nginx проксирует для клиентов маршруты предметного API. 
Внутренние обращения приложений передают исходный Bearer-токен там, где он указан в таблице.

| Кто вызывает | Сервис и метод | Что возвращается и как передаётся доступ |
|---|---|---|
| `booking-service`, `communication-service` | `listing-service`: `GET /api/v1/internal/listings/{listingId}/snapshot` | `ListingSnapshot` с состоянием и условиями объявления. Bearer JWT. |
| `user-service` | `listing-service`: `GET /api/v1/internal/users/{userId}/listings` | Список объявлений владельца для полного профиля. Bearer JWT. |
| Внутренний маршрут listing | `listing-service`: `GET /api/v1/internal/users/{userId}/listings/daily` | Список посуточных объявлений владельца. Bearer JWT. В текущем сборщике профиля используется маршрут без `/daily`. |
| `user-service` | `booking-service`: `GET /api/v1/internal/users/{userId}/bookings/guest` и `GET /api/v1/internal/users/{userId}/bookings/owner` | Два списка бронирований для полного профиля. Bearer JWT. |
| `user-service` | `communication-service`: `GET /api/v1/internal/users/{userId}/rents/guest` и `GET /api/v1/internal/users/{userId}/rents/owner` | Два списка заявок для полного профиля. Bearer JWT. |
| `notification-service` | `user-service`: `GET /api/v1/internal/users/{userId}/notification-address` | `NotificationAddressResponse`. Сервис передаёт `X-Internal-Service-Token`, который проверяет контроллер. |

Также мониторинг использует служебные маршруты Spring Actuator `/actuator/health` и `/actuator/prometheus`. 
На облаке также есть общий Swagger UI доступный по `/docs/`. В процессе работы 7 также был создан маршрут 
`GET /api/v1/listings/_debug/sentry-error`, который регистрируется только при включённом `SENTRY_TEST_ENDPOINT_ENABLED` 
и служит для проверки Sentry.

[Документация API и коллекция Postman](api/index.md)

## Контракт уведомлений Kafka

Топик `email-notifications` имеет одну партицию и одну реплику. Ключ сообщения - строковый `eventId`, 
значение - JSON `EmailNotificationEvent`. Сообщения из этого топика читает `notification-service`. 
Общие поля сообщения: `eventId`, `type`, `recipientUserId`.

| Источник | Событие | Получатель и данные |
|---|---|---|
| `user-service` | `EMAIL_VERIFICATION` | Пользователь после регистрации или повторного запроса письма. В событии передаётся `verificationToken`. |
| `booking-service` | `BOOKING_CREATED` | Владелец объявления. |
| `booking-service` | `BOOKING_ACCEPTED` | Гость. |
| `booking-service` | `BOOKING_CANCELED`, `BOOKING_COMPLETED` | Гость и владелец получают отдельные события. |

События бронирования передают `bookingId`, `listingId`, `startDate`, `endDate`, `amount` и `bookingStatus`. 
Запись в outbox выполняется в транзакции изменения предметных данных. При ошибке публикации она остаётся доступной для 
повторной отправки. Потребитель использует inbox для дедупликации по `eventId`, получает адрес через `user-service` и 
отправляет письмо в SMTP. Повторяемые ошибки обрабатываются с задержкой 5 секунд. Некорректные сообщения, распознанные 
как неповторяемые, повторно не обрабатываются.

## Параметры подключения

| Переменные | Где используются |
|---|---|
| `SPRING_DATASOURCE_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Пять приложений и мигратор. `POSTGRES_DB` задаёт имя БД для локального Compose. |
| `JWT_SECRET` | Общий ключ JWT приложений. |
| `SERVICES_LISTING_BASE_URL` | В `booking-service`, `communication-service` и `user-service`. |
| `SERVICES_BOOKING_BASE_URL`, `SERVICES_COMMUNICATION_BASE_URL` | В `user-service` при сборке полного профиля. |
| `SERVICES_USER_BASE_URL` | В `notification-service` для получения адреса. |
| `INTERNAL_SERVICE_TOKEN` | В `user-service` и `notification-service` для внутреннего запроса адреса. |
| `KAFKA_BOOTSTRAP_SERVERS`, `EMAIL_NOTIFICATIONS_TOPIC` | В `user-service`, `booking-service` и `notification-service`. |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM` | В `notification-service`. Тестовый SMTP по умолчанию в Compose и Kubernetes — `mailhog:1025`. |
