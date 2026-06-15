# Link Tracker

Сервис для отслеживания обновлений по ссылкам из Telegram-бота.

Проект состоит из модулей:

- `bot` - Telegram-бот, HTTP/gRPC endpoint и Kafka consumer для получения уведомлений.
- `scrapper` - сервис подписок, хранения ссылок, кэширования списка ссылок и периодического опроса GitHub/StackOverflow.
- `ai-agent` - Kafka-сервис между Scrapper и Bot: фильтрует raw-обновления и суммаризирует длинные описания.

## Требования

- JDK 25
- Docker и Docker Compose
- токен Telegram-бота

## Настройка окружения

Создайте файл `.env` в корне проекта. Он добавлен в `.gitignore`.

```properties
TELEGRAM_TOKEN=your-token
SCRAPPER_DB_NAME=link_tracker
SCRAPPER_DB_USERNAME=postgres
SCRAPPER_DB_PASSWORD=postgres
APP_ACCESS_TYPE=SQL
APP_NOTIFICATION_TRANSPORT=KAFKA
APP_KAFKA_RAW_UPDATES_TOPIC=link.raw-updates
APP_KAFKA_PROCESSED_UPDATES_TOPIC=link.processed-updates
APP_KAFKA_DLQ_TOPIC=link.processed-updates-dlq
APP_KAFKA_RETRY_ATTEMPTS=3
AI_AGENT_STOP_WORDS=spam,ads,promo
AI_AGENT_EXCLUDED_AUTHORS=bot-user
AI_AGENT_MIN_LENGTH=20
AI_AGENT_SUMMARIZATION_THRESHOLD=500
VALKEY_NODES=localhost:6379,localhost:6380,localhost:6381
APP_LINKS_CACHE_ENABLED=true
APP_LINKS_CACHE_TTL=PT5M
APP_LINKS_CLIENT_CACHE_ENABLED=true
APP_SCHEDULER_BATCH_SIZE=100
APP_SCHEDULER_THREADS=4
GITHUB_TOKEN=
STACKOVERFLOW_KEY=
STACKOVERFLOW_ACCESS_KEY=
```

`APP_ACCESS_TYPE` задаёт реализацию слоя хранения:

- `SQL` - raw SQL через `JdbcClient`.
- `ORM` - Spring Data JPA.
- `IN_MEMORY` - хранение в памяти.

`APP_NOTIFICATION_TRANSPORT` задаёт транспорт уведомлений из Scrapper в Bot:

- `KAFKA` - асинхронная доставка через Kafka, значение по умолчанию.
- `HTTP` - синхронная доставка через HTTP endpoint `/updates`.

## Запуск через Docker Compose

```bash
docker compose up --build
```

После запуска доступны:

- bot: `http://localhost:8080`
- scrapper: `http://localhost:8081`
- ai-agent: `http://localhost:8082`
- PostgreSQL: `localhost:2345`
- Valkey cluster:
  - `localhost:6379`
  - `localhost:6380`
  - `localhost:6381`
- Kafka broker:
  - `localhost:29092`

Compose поднимает один брокер Kafka в KRaft-режиме. Топики создаются сервисом `kafka-init`:

- `link.raw-updates` - raw-обновления от Scrapper.
- `link.processed-updates` - обновления после фильтрации и суммаризации AI Agent.
- `link.processed-updates-dlq` - сообщения, которые Bot не смог обработать после повторных попыток.

Для основного топика выбрано 3 партиции и replication factor 1: локальный compose остаётся компактным, но сохраняет параллелизм обработки в рамках одного брокера. Для DLQ используется 1 партиция и replication factor 1, потому что это локальная инфраструктура разработки.

Compose также поднимает кластер Valkey из трёх нод. Кластер создаётся сервисом `valkey-init`, данные каждой ноды хранятся в отдельном named volume.

## Запуск из IDE

1. Запустите инфраструктуру:

```bash
docker compose up postgres kafka kafka-init valkey-1 valkey-2 valkey-3 valkey-init
```

2. Запустите `ScrapperApplication`.
3. Запустите `AiAgentApplication`.
4. Запустите `BotApplication`.

Scrapper при старте применяет Liquibase-миграции из `migrations/changelog-master.yaml`.

## Valkey Cache

Scrapper кэширует результат `GET /links` в Valkey. Ключ строится по заголовку `Tg-Chat-Id`, значение хранится как JSON тела ответа `ListLinksResponse`.

Настройки:

- `spring.data.redis.cluster.nodes` / `VALKEY_NODES` - адреса нод Valkey.
- `app.cache.links.enabled` / `APP_LINKS_CACHE_ENABLED` - включает кэширование списка ссылок.
- `app.cache.links.ttl` / `APP_LINKS_CACHE_TTL` - TTL записи в кэше.
- `app.cache.links.key-prefix` / `APP_LINKS_CACHE_KEY_PREFIX` - префикс ключей.
- `app.cache.links.client-side-enabled` / `APP_LINKS_CLIENT_CACHE_ENABLED` - включает локальный client-side cache поверх Valkey.

Кэш инвалидируется при успешном добавлении или удалении ссылки пользователя. Если запись не десериализуется, Scrapper удаляет её и заново формирует ответ из основного хранилища.

Client-side cache хранит уже десериализованный `ListLinksResponse` в памяти Scrapper до того же TTL, что и запись в Valkey. Это убирает повторный сетевой вызов к Valkey для горячих `GET /links`, а явная инвалидация при `POST /links` и `DELETE /links` не даёт возвращать устаревший список после изменения подписок.

Интеграционный тест `ValkeyLinkListCacheTest` проверяет:

- сохранение ответа в Valkey в JSON-формате;
- истечение записи по TTL;
- повторный `GET /links` без повторного чтения из репозитория;
- инвалидацию при `POST /links` и `DELETE /links`.
- чтение из client-side cache без обращения к Valkey;
- истечение client-side cache по TTL.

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

Scrapper публикует raw `LinkUpdate` в JSON-формате в топик `app.kafka.raw-updates-topic`.

AI Agent читает raw-обновления, отбрасывает сообщения по стоп-словам, исключённым авторам и минимальной длине, суммаризирует описания длиннее `ai-agent.summarization.threshold` и публикует результат в `app.kafka.processed-updates-topic`.

Bot читает processed-топик через `KafkaLinkUpdateListener`, валидирует сообщение и отправляет уведомление пользователю через Telegram API. Ошибки бизнес-обработки повторяются заданное количество раз, после чего сообщение отправляется в DLQ.

Настройки Bot:

- `app.kafka.processed-updates-topic` - входной топик Bot.
- `app.kafka.dlq-topic` - DLQ-топик.
- `app.kafka.retry-attempts` - количество попыток обработки.
- `app.kafka.retry-backoff` - задержка между попытками.

Настройки AI Agent:

- `app.kafka.raw-updates-topic` - входной топик AI Agent.
- `app.kafka.processed-updates-topic` - выходной топик AI Agent.
- `ai-agent.filtering.stop-words` - список стоп-слов.
- `ai-agent.filtering.excluded-authors` - список исключённых авторов.
- `ai-agent.filtering.min-length` - минимальная длина описания.
- `ai-agent.summarization.threshold` - порог суммаризации-заглушки.

## Отчёт по кэшированию

Для `GET /links` кэширование убирает повторное чтение списка ссылок из основного хранилища до истечения TTL или изменения подписок. В тестовом сценарии `ValkeyLinkListCacheTest` два последовательных чтения одного чата вызывают репозиторий один раз; после добавления или удаления ссылки следующий запрос снова обращается к репозиторию и обновляет кэш.

Ожидаемый эффект на нагрузке с преобладанием чтений: снижение среднего времени ответа `GET /links` и уменьшение нагрузки на PostgreSQL, потому что самые частые повторные запросы обслуживаются из Valkey.

## Проверки

```bash
./mvnw test
./mvnw package -DskipTests=true
./mvnw compile -am spotless:check modernizer:modernizer spotbugs:check pmd:check pmd:cpd-check
./mvnw verify
```

На Windows используйте `mvnw.cmd`.

Интеграцию raw Kafka -> AI Agent -> processed Kafka локально проверяет тест:

```bash
./mvnw -pl ai-agent -Dtest=RawLinkUpdateKafkaIntegrationTest test
```

Интеграцию processed Kafka -> Bot локально проверяет тест:

```bash
./mvnw -pl bot -am -Dtest=KafkaLinkUpdateIntegrationTest test
```

Кэширование `GET /links` в Valkey проверяет тест:

```bash
./mvnw -pl scrapper -am -Dtest=ValkeyLinkListCacheTest test
```

