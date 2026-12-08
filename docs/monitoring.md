# Мониторинг

Prometheus собирает метрики приложений, Blackbox Exporter проверяет их HTTP-эндпоинты. Grafana показывает метрики и логи. В Kubernetes Alloy читает логи подов и передаёт их в Loki. MailHog принимает тестовые письма приложения и уведомления Grafana.

## Проверка локально

- Откройте [Grafana](http://localhost:3000) и выберите дашборд RentingService. После тестового API-запроса проверьте панель HTTP-метрик и логи нужного сервиса.
- Откройте [MailHog](http://localhost:8025). После регистрации проверьте письмо подтверждения. При проверке алерта Grafana убедитесь, что в MailHog пришло соответствующее уведомление.

## Проверка в Kubernetes

Выполните `kubectl -n default get pods`, чтобы проверить статусы. Для просмотра логов отдельного сервиса используйте `kubectl -n default logs deployment/booking-service --tail=100`.

Пробросьте нужный порт в отдельном терминале:

```powershell
kubectl -n default port-forward svc/grafana 3000:3000
kubectl -n default port-forward svc/mailhog 8025:8025
```

Откройте Grafana или MailHog по указанному локальному адресу. Если порт уже занят локальным Compose, измените число слева от двоеточия.
