# Локальный запуск

Понадобятся Docker Desktop с Docker Compose, Git и терминал PowerShell. Команды запускайте из корня репозитория.

1. Создайте `.env` из шаблона.

   ```powershell
   Copy-Item .env.example .env
   ```

2. Откройте `.env` и задайте свои значения.

   | Переменные | Что указать |
   |---|---|
   | `POSTGRES_DB` | `renting_service` |
   | `POSTGRES_USER`, `POSTGRES_PASSWORD` | Учётные данные локальной PostgreSQL. Для уже созданной базы они должны совпадать с её текущими настройками. |
   | `JWT_SECRET`, `INTERNAL_SERVICE_TOKEN` | Отдельные случайные значения для JWT и служебного доступа. Для JWT используйте минимум 32 символа. |
   | `GRAFANA_ADMIN_PASSWORD` | Пароль локального администратора Grafana. |
   | `RENTING_IMAGE_TAG` | Локальный тег собственных образов, например `local`. |

3. Соберите образы и запустите стенд.

   ```powershell
   docker compose -f compose.build.yaml build
   docker compose up -d
   docker compose ps -a
   curl.exe --fail http://localhost:8080/api/v1/listings
   ```

Мигратор должен завершиться с `Exited (0)`, а публичный поиск объявлений — вернуть HTTP `200`. Если запрос возвращает `502`, проверьте состояние Java-сервисов и логи мигратора командой `docker compose logs migrator listing-service`.

| Интерфейс | Адрес |
|---|---|
| HTTP API и `baseUrl` для Postman Local | [localhost:8080](http://localhost:8080) |
| Swagger UI объявлений | [localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html) |
| Swagger UI бронирований и оплат | [localhost:8082/swagger-ui.html](http://localhost:8082/swagger-ui.html) |
| Swagger UI аренды и чатов | [localhost:8083/swagger-ui.html](http://localhost:8083/swagger-ui.html) |
| Swagger UI пользователей | [localhost:8084/swagger-ui.html](http://localhost:8084/swagger-ui.html) |
| MailHog | [localhost:8025](http://localhost:8025) |
| Grafana | [localhost:3000](http://localhost:3000) |

Для остановки стенда выполните `docker compose stop`.
