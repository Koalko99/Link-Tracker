# Observability

## Run

Start the application stack with monitoring:

```bash
TELEGRAM_TOKEN=dummy-token docker compose up -d --build
```

Useful local URLs:

- Bot: `http://localhost:8080`
- Bot metrics: `http://localhost:8011/metrics`
- Scrapper: `http://localhost:8081`
- Scrapper metrics: `http://localhost:8081/metrics`
- Prometheus: `http://localhost:9091`
- Grafana: `http://localhost:3000`

Grafana credentials default to `admin` / `admin`. They can be changed with
`GRAFANA_ADMIN_USER` and `GRAFANA_ADMIN_PASSWORD`.

## Metrics

Both Bot and Scrapper expose Prometheus metrics through Spring Boot Actuator and
Micrometer Prometheus registry. Standard JVM and HTTP server metrics are exposed
alongside application business metrics.

Scrapper business metrics:

- `links_on_track_total{tracked_source}`: gauge with the number of tracked links
  split by `github`, `stackoverflow`, and `other`.
- `request_duration_ms_total{scope, scope_type}`: histogram-like summary for
  Scrapper operations. Current scopes are `database` and `external_source`.
- `api_requests_total{source}`: counter for incoming Scrapper API requests.

Bot business metrics:

- `command_requests_total{command}`: counter for processed bot commands.
- `command_duration_ms_total{scope, scope_type}`: histogram-like summary for
  command handling duration.
- `telegram_updates_total`: counter for incoming Telegram updates handled by Bot.
- `telegram_api_requests_total`: counter for requests sent to Telegram API.
- `sent_notification_total`: counter for sent notifications.

Prometheus adds these scrape labels:

- `application`: `bot` or `scrapper`
- `service_type`: `bot` or `scrapper`

## Dashboards

Grafana provisioning is stored in `observability/grafana/provisioning`.
Dashboard JSON files are stored in `observability/grafana/dashboards`.

Provisioned dashboards:

- `Link Tracker RED`
  - HTTP request rate
  - HTTP 5xx error rate
  - HTTP duration percentiles
  - JVM memory usage
- `Link Tracker Business Metrics`
  - Bot commands per second
  - tracked links by source
  - scrape duration p50/p95/p99 by source
  - bot command duration p50/p95/p99
  - Telegram updates
  - sent notifications

Both dashboards have an `application` variable. The business dashboard also has
a `service_type` variable for filtering by `bot` or `scrapper`.

## Alerting

Grafana alert provisioning is stored in
`observability/grafana/provisioning/alerting/ram-alert.yaml`.

The configured alert is `High JVM memory usage`. It fires when heap usage is
above 85% for two minutes.

## PromQL

The full list of dashboard queries is duplicated in `example_pql.txt`.

Key examples:

```promql
sum by (application, method, uri) (rate(http_server_requests_seconds_count{application=~"$application"}[5m]))
sum by (application, status) (rate(http_server_requests_seconds_count{application=~"$application", status=~"5.."}[5m]))
histogram_quantile(0.95, sum by (le, application) (rate(http_server_requests_seconds_bucket{application=~"$application"}[5m])))
sum by (tracked_source) (links_on_track_total{application=~"$application", service_type=~"$service_type"})
histogram_quantile(0.95, sum by (le, scope_type) (rate(request_duration_ms_total_bucket{scope="external_source"}[5m])))
sum(rate(sent_notification_total{application=~"$application"}[5m]))
```

