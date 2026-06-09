# Link Tracker

Сервис для отслеживания обновлений по ссылкам из Telegram-бота.

Проект состоит из модулей:

- `bot` - Telegram-бот, HTTP/gRPC endpoint и Kafka consumer для получения уведомлений.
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
APP_NOTIFICATION_TRANSPORT=KAFKA
APP_KAFKA_UPDATES_TOPIC=link-updates
APP_KAFKA_DLQ_TOPIC=link-updates-dlq
APP_KAFKA_RETRY_ATTEMPTS=3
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

`APP_NOTIFICATION_TRANSPORT` задаёт транспорт уведомлений из Scrapper в Bot:

- `KAFKA` - асинхронная доставка через Kafka, значение по умолчанию
- `HTTP` - синхронная доставка через HTTP endpoint `/updates`

## Запуск через Docker Compose

```bash
docker compose up --build
```

После запуска доступны:

- bot: `http://localhost:8080`
- scrapper: `http://localhost:8081`
- ai-agent: `http://localhost:8082`
- PostgreSQL: `localhost:2345`
- Kafka brokers:
  - `localhost:29092`
  - `localhost:39092`
  - `localhost:49092`

Compose поднимает три брокера Kafka и Zookeeper. Топики создаются сервисом `kafka-init`:

- `link-updates` - основные уведомления
- `link-updates-dlq` - сообщения, которые не удалось обработать

Для основного топика выбрано 6 партиций и replication factor 3: это даёт параллелизм обработки и сохраняет доступность при отказе одного брокера. Для DLQ используется 3 партиции и replication factor 3, потому что объём таких сообщений ниже, но их нельзя терять.

## Запуск из IDE

1. Запустите инфраструктуру:

```bash
docker compose up postgres zookeeper kafka-1 kafka-2 kafka-3 kafka-init
```

2. Запустите `ScrapperApplication`.
3. Запустите `BotApplication`.

Scrapper при старте применяет Liquibase-миграции из `migrations/changelog-master.yaml`.

## Планировщик Scrapper

Scrapper по расписанию обрабатывает сохранённые ссылки батчами и отправляет уведомления в Bot через выбранный транспорт.

Настройки:

- `app.scheduler.interval` - интервал между проверками.
- `app.scheduler.batch-size` - размер батча ссылок.
- `app.scheduler.threads` - количество потоков обработки батча.

Поддерживаемые обновления:

- GitHub: новые Issue и Pull Request.
- StackOverflow: новые ответы и комментарии к вопросу.

## Kafka

Scrapper публикует `LinkUpdate` в JSON-формате в топик `app.kafka.updates-topic`.

Bot читает этот топик через `KafkaLinkUpdateListener`, валидирует сообщение и отправляет уведомление пользователю через Telegram API. Ошибки бизнес-обработки повторяются заданное количество раз, после чего сообщение отправляется в DLQ.

Настройки Bot:

- `app.kafka.updates-topic` - основной топик.
- `app.kafka.dlq-topic` - DLQ-топик.
- `app.kafka.retry-attempts` - количество попыток обработки.
- `app.kafka.retry-backoff` - задержка между попытками.

## Проверки

```bash
./mvnw test
./mvnw package -DskipTests=true
./mvnw compile -am spotless:check modernizer:modernizer spotbugs:check pmd:check pmd:cpd-check
./mvnw verify
```

На Windows используйте `mvnw.cmd`.

Интеграцию Scrapper -> Kafka -> Bot локально проверяет тест:

```bash
./mvnw -pl bot -am -Dtest=KafkaLinkUpdateIntegrationTest test
```

