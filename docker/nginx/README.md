# Nginx reverse proxy

- `http://localhost:8081/swagger-ui.html` — listing-service
- `http://localhost:8082/swagger-ui.html` — booking-service
- `http://localhost:8083/swagger-ui.html` — communication-service
- `http://localhost:8084/swagger-ui.html` — user-service

Each documentation listener also proxies that service's public API paths, so Swagger's “Try it out” requests use the same port as the UI. It forwards the shared proxy headers, including a valid `Host` header. Internal `/api/v1/internal/**` paths are not exposed. Compose binds these ports to `127.0.0.1`; a host-level HTTPS Nginx can proxy to them for remote access.
