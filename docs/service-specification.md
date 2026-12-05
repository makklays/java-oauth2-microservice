# Service Specification: OAuth2 & Identity Service (`oauth2-service`)
**Автор:** Александр Кузив  
**Проект:** <a href="https://github.com/makklays/secure-credit-hub">Secure Credit Hub</a>

## 1. Business Capability & Domain (Бизнес-контекст)
* **Domain (DDD Context):** Ограниченный контекст управления учётными записями, аутентификации и выпуска токенов (`Identity & Access Management`).
* **Responsibility:** Отвечает за регистрацию пользователей, проверку учётных данных (хэширование паролей через `PasswordEncoder`), выпуск короткоживущих `Access Token` (JWT с подписью `RS256` и списком ролей) и управление долгоживущими `Refresh Token` (с привязкой к IP-адресу и `User-Agent`).

## 2. Architectural Design Decisions (Архитектурные решения)
* **Reactive Non-Blocking Stack:** Построен на Spring WebFlux и реактивном драйвере **R2DBC** для обработки запросов аутентификации без блокировки потоков.
* **Asymmetric JWT Signing (`RS256`):** Для подписи `Access Token` используется приватный RSA-ключ (`JwtKeyProvider`), передаваемый через Kubernetes `Secret` / volume. Это позволяет горизонтально масштабировать сервис на несколько реплик без рассинхронизации ключей, а `API Gateway` и остальные микросервисы могут валидировать токены локально по публичному ключу без лишних сетевых запросов в `oauth2-service`.
* **Token Lifecycle & Session Audit:** `Refresh Token` сохраняются в БД с фиксацией IP и `User-Agent` клиента, что позволяет отслеживать сессии и отзывать скомпрометированные токены.
* **Data Isolation (Database per Service):** Сервис имеет собственную изолированную базу данных **`ms_oauth2`** (PostgreSQL), схема которой версионируется через **Flyway**.

## 3. API & Integration Contracts (Контракты и Эндпоинты)

### HTTP Endpoints

| Method | Path                           | Auth Required | Roles | Description                                          |
|:-------|:-------------------------------|:--------------|:------|:-----------------------------------------------------|
| `GET`  | `/api/v1/oauth2/test`          | No            | -     | Проверка доступности контроллера                     |
| `POST` | `/api/v1/oauth2/registration`  | No            | -     | Регистрация нового пользователя и выдача пары токенов |
| `POST` | `/api/v1/oauth2/login`         | No            | -     | Аутентификация пользователя и выдача пары токенов     |
| `POST` | `/api/v1/oauth2/refresh-token` | No            | -     | Выпуск новой пары токенов по валидному `Refresh Token` |

### Optional / Context Headers (Опциональные заголовки контекста)
* `X-Correlation-ID` *(optional)*: Сквозной UUID для распределённого трассирования запросов (генерируется на уровне `API Gateway`).
* `X-Forwarded-For` *(optional)*: Оригинальный IP-адрес клиента, пробрасываемый через `API Gateway` для аудита сессий.

## 4. Token Issuance & Refresh Flow (Поток выдачи и обновления токенов)
1. **Registration / Login:** Валидация входного DTO (`UserRegistrationDto` / `LoginRequestDto`), проверка/хэширование пароля, извлечение IP-адреса и `User-Agent` из `ServerHttpRequest`.
2. **Token Generation (`TokenService` + `JwtTokenService`):** Генерация `Access Token` (срок жизни — 1 час, payload содержит `sub = userId` и `claim("roles")`) и сохранение записи `Refresh Token` в PostgreSQL (`ms_oauth2`).
3. **Token Refresh:** Проверка валидности и срока действия `refreshToken` из `RefreshTokenRequestDto`, выпуск обновлённой пары токенов.

## 5. Deployment, Observability & Monitoring (Развёртывание и наблюдаемость)
* **Containerization & Orchestration:** Упакован в multi-stage Docker-образ (`eclipse-temurin:17-jre-alpine`), подготовлен к локальному запуску через `Docker Compose` и оркестрации в **Kubernetes / Minikube** (`Deployment`, `ClusterIP Service` на порту `8091`, `Secret` для БД и RSA-ключа).
* **Health Checks & Metrics:** Spring Boot Actuator (`/actuator/health/liveness`, `/actuator/health/readiness`, `/actuator/metrics`, `/actuator/info`).
* **Logs Pattern:** Стандартизированный формат логирования `[Correlation-ID: {uuid}] [Service: OAUTH2-SERVICE] [Message]`.

## 6. Technical Debt & Future Roadmap (Технический долг)
1. **Token Blacklist & Refresh Token Rotation (Redis):** Внедрить хранение списка отозванных `Access Token` (Blacklist с TTL равным остатку жизни токена) в **Redis** для мгновенного прекращения доступа при принудительном выходе из системы (`logout`) или блокировке пользователя администратором до истечения срока действия JWT, а также обязательную ротацию одноразовых `Refresh Token`.
2. **JWKS Endpoint (`/.well-known/jwks.json`):** Добавить стандартный эндпоинт публикации публичного RSA-ключа, чтобы `API Gateway` автоматически подтягивал его при ротации ключей.
3. **Rate Limiting / Brute-Force Protection:** Добавить защиту эндпоинтов `/login` и `/registration` от перебора паролей (ограничение попыток входа по IP/логину).
4. **Full OAuth2 / OpenID Connect (OIDC) Support:** Расширить текущий механизм кастомной JWT-аутентификации до полноценного OAuth2 / OIDC Authorization Server (поддержка `Authorization Code Flow` с PKCE, `client_id` / `client_secret`, а также социальный вход через внешние провайдеры — Google, GitHub).

