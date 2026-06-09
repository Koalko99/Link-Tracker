# Link Tracker

Сервис для отслеживания обновлений по ссылкам из Telegram-бота.

Проект состоит из нескольких модулей:

- `bot` - Telegram-бот и HTTP/gRPC endpoint для получения уведомлений.
- `scrapper` - сервис подписок, хранения ссылок и периодического опроса GitHub/StackOverflow.
- `ai-agent` - отдельный сервис из шаблона проекта.

## Требования

- JDK 25
- Docker и Docker Compose
- токен Telegram-бота

## Настройка окружения

Создайте файл `.env` в корне проекта. Он уже добавлен в `.gitignore`.

```properties
TELEGRAM_TOKEN=your-token
SCRAPPER_DB_NAME=link_tracker
SCRAPPER_DB_USERNAME=postgres
SCRAPPER_DB_PASSWORD=postgres
APP_ACCESS_TYPE=SQL
APP_SCHEDULER_BATCH_SIZE=100
APP_SCHEDULER_THREADS=4
GITHUB_TOKEN=
STACKOVERFLOW_KEY=
STACKOVERFLOW_ACCESS_KEY=
```

`APP_ACCESS_TYPE` задаёт реализацию слоя хранения:

- `SQL` - raw SQL через `JdbcClient`
- `ORM` - Spring Data JPA
- `IN_MEMORY` - хранение в памяти

## Запуск через Docker Compose

```bash
docker compose up --build
```

После запуска доступны:

- bot: `http://localhost:8080`
- scrapper: `http://localhost:8081`
- ai-agent: `http://localhost:8082`
- PostgreSQL: `localhost:2345`

## Запуск из IDE

1. Запустите PostgreSQL:

```bash
docker compose up postgres
```

2. Запустите `ScrapperApplication`.
3. Запустите `BotApplication`.

Scrapper при старте применяет Liquibase-миграции из `migrations/changelog-master.yaml`.

## Планировщик Scrapper

Scrapper по расписанию обрабатывает сохранённые ссылки батчами и отправляет уведомления в bot через HTTP.

Настройки:

- `app.scheduler.interval` - интервал между проверками.
- `app.scheduler.batch-size` - размер батча ссылок.
- `app.scheduler.threads` - количество потоков обработки батча.

Поддерживаемые обновления:

- GitHub: новые Issue и Pull Request.
- StackOverflow: новые ответы и комментарии к вопросу.

## Проверки

```bash
./mvnw test
./mvnw package -DskipTests=true
./mvnw compile -am spotless:check modernizer:modernizer spotbugs:check pmd:check pmd:cpd-check
```

На Windows используйте `mvnw.cmd`.
