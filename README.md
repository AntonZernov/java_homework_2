# Content Management API

REST API для управления статьями, видео, подкастами и эпизодами подкастов на Spring Boot.

## Системные требования

- **Java**: 21
- **Maven**: 3.8+
- **Docker и Docker Compose**: 20
- **PostgreSQL**: 17 (включено через Docker Compose)
- **Redis**: 7 (включено через Docker Compose, образ `redis:7-alpine`)

## Возможности

- RESTful API для CRUD-операций со статьями, видео, подкастами и эпизодами подкастов
- Swagger UI для документации API
- Flyway-миграции базы данных
- Валидация входных данных
- Готовая конфигурация Docker Compose с PostgreSQL и Redis
- Кеширование в Redis через `@Cacheable`
- Статистика просмотров и рейтинг популярного контента на Redis Sorted Sets

## API Endpoints

Все запросы: `http://localhost:8080`. Даты и время передаются в ISO-формате (`2026-12-03T10:15:00`, `00:04:24`).

### Статьи

| Метод | Endpoint | Параметры | Описание |
|-------|----------|-----------|----------|
| GET | `/articles` | `title`, `author` — необязательные, поиск по части строки | Список статей |
| GET | `/articles/{id}` | `id` — ID статьи | Статья по ID |
| POST | `/articles` | `title` (обяз., до 255), `text` (обяз.), `author` (обяз., до 150) | Создать статью |
| PATCH | `/articles/{id}` | `id` + любые из `title`, `text`, `author` | Обновить статью |
| DELETE | `/articles/{id}` | `id` | Удалить статью |
| GET | `/articles/popular` | — | Топ-10 статей за текущий час |

### Видео

| Метод | Endpoint | Параметры | Описание |
|-------|----------|-----------|----------|
| GET | `/videos` | `title` (до 255), `url` (до 1024), `durationFrom`, `durationTo` (`HH:mm:ss`) — все необязательные | Список видео |
| GET | `/videos/{id}` | `id` | Видео по ID |
| POST | `/videos` | `title` (обяз., до 255), `url` (обяз., до 1024), `duration` (обяз., `HH:mm:ss`) | Создать видео |
| PATCH | `/videos/{id}` | `id` + любые из `title`, `url`, `duration` | Обновить видео |
| DELETE | `/videos/{id}` | `id` | Удалить видео |
| GET | `/videos/popular` | — | Топ-10 видео за текущий час |

### Подкасты

| Метод | Endpoint | Параметры | Описание |
|-------|----------|-----------|----------|
| GET | `/podcasts` | `title` — необязательный | Список подкастов |
| GET | `/podcasts/{id}` | `id` | Подкаст по ID |
| POST | `/podcasts` | `title` (обяз., до 255) | Создать подкаст |
| PATCH | `/podcasts/{id}` | `id` + `title` | Обновить подкаст |
| DELETE | `/podcasts/{id}` | `id` | Удалить подкаст (вместе с эпизодами) |
| GET | `/podcasts/{podcastId}/episodes` | `podcastId` + необязательные `episodeNumber`, `title` | Эпизоды подкаста |
| POST | `/podcasts/{podcastId}/episodes` | `podcastId` + `episodeNumber` (обяз.), `title` (обяз., до 255), `audioUrl` (обяз., до 1024), `duration` (обяз.) | Добавить эпизод |
| GET | `/podcasts/popular` | — | Топ-10 подкастов за текущий час |

### Эпизоды подкастов

| Метод | Endpoint | Параметры | Описание |
|-------|----------|-----------|----------|
| GET | `/episodes/{episodeId}` | `episodeId` | Эпизод по ID |
| PATCH | `/episodes/{episodeId}` | `episodeId` + любые из `title`, `audioUrl`, `duration` | Обновить эпизод |
| DELETE | `/episodes/{episodeId}` | `episodeId` | Удалить эпизод |
| GET | `/episodes/popular` | — | Топ-10 эпизодов за текущий час |

Просмотры учитываются автоматически: каждый успешный GET по материалу (по ID или списком) увеличивает его счётчик в рейтинге на текущий час.

### Коды ответов

| Код | Когда |
|-----|-------|
| 200 | Успешный GET/PATCH |
| 201 | Объект создан (POST) |
| 204 | Удалено (DELETE) |
| 400 | Не прошла валидация или кривой параметр |
| 404 | Объект не найден |
| 503 | Недоступна БД или Redis |

## Запуск локально

### Запуск приложения одной командой

```bash
docker compose up --build
```

Запуск одной командой может выполняться длительное время из-за создания maven cache в образе докера.
Для ускорения процесса можно вручную выполнить сборку:
```bash
 mvn clean package
 ```
заменить содержимое Dockerfile на:
```commandline
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```
и запустить docker compose.
```bash
docker compose up --build
```
Будут запущены:
- **PostgreSQL 17** на порту `5433`
- **Redis 7** на порту `6379`
- **Spring Boot приложение** на порту `8080`

### Доступ к приложению

- Приложение: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- PostgreSQL: `localhost:5433`
- Redis: `localhost:6379`

### Остановка сервисов

```bash
docker compose down
```

Для удаления томов и данных (включая кеш Redis):

```bash
docker compose down -v
```

## Сборка

### Сборка JAR

```bash
mvn clean package
```
Для удобства тестирования в БД создан стартовый набор данных.

## Тестовый сценарий

Проверка кеша и рейтинга вручную, по шагам.

**1. Запустить приложение**

```bash
docker compose up --build
```

Дождаться, пока `http://localhost:8080/articles` начнёт отвечать.

**2. Кеш пополняется при чтении**

```bash
curl http://localhost:8080/articles
```

Должен появиться ключ `content:cache:articles::find::`. Запрос по одному:

```bash
curl http://localhost:8080/articles/1
```

В ключе лежит JSON статьи. Время жизни — 10 минут (`ttl` покажет около 600).

**3. Кеш сбрасывается при изменении**

```bash
curl -X PATCH http://localhost:8080/articles/1 \
  -H 'Content-Type: application/json' \
  -d '{"title":"Новый заголовок"}'
```

Список ключей пуст — кеш статей очищен. Следующий GET вернёт уже обновлённый заголовок.

**4. Просмотры попадают в рейтинг**

```bash
curl http://localhost:8080/articles/1
curl http://localhost:8080/articles/1
curl http://localhost:8080/articles/2
```
В Redis по ключу `content:ranking:ARTICLE:hour:` появятся записи рейтинга.
У статьи `1` будет `2`, у статьи `2` — `1`. Ключ содержит тип контента и текущий час.

**5. Топ-10 через API**

```bash
curl http://localhost:8080/articles/popular
```

Аналогично работают `/videos/popular`, `/podcasts/popular`, `/episodes/popular`.

**6. Удаление убирает из рейтинга**

```bash
curl -X DELETE http://localhost:8080/articles/2
```

Статьи `2` в рейтинге больше нет.

## Postman

Коллекция для всех эндпоинтов: postman/postman_collection.json.
