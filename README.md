# Token spend guardian

Token spend guardian records LLM calls from work and side projects, prices them from a local catalog, and flags wasteful prompts. It is a cousin of a token-trimmer: it does not rewrite prompts. It tells you which calls burned money.

The service stores prompt tokens, completion tokens, cached tokens, the model, and a cost estimate. It does not store prompt text and it does not call model providers. Clients send a SHA-256 and a 64-bit simhash. There is no field for a provider API key.

## Features

- `POST /api/v1/usage` ingests one call and returns the priced event plus any alerts. A repeated `project` + `requestId` is a replay.
- Rules flag a huge system prompt, a near-duplicate fingerprint inside a time window, and low cache reuse on a large prompt.
- Daily and weekly digests summarize calls, tokens, estimated cost, estimated waste, and breakdowns by model, project, and rule.
- A scheduler writes the previous day's digest and the previous week's digest.
- Micrometer counters are scraped at `/actuator/prometheus`.
- Alerts and digests can be posted to a webhook. An email stub records the message it would send. Neither path embeds a provider key. SMTP is not configured.

## Stack

Java 21, Spring Boot 4.1, Spring MVC, Spring Data JPA, Flyway, Hibernate, Micrometer, JUnit 5. The default database is in-memory H2. Docker Compose runs PostgreSQL.

## Run

```bash
mvn spring-boot:run
```

The API listens on port 8080. H2 is created in memory and Flyway applies `src/main/resources/db/migration`.

```bash
curl -s http://localhost:8080/
curl -s http://localhost:8080/actuator/health
```

Ingest a call. `promptHash` and `promptSimhash` come from `PromptSimHash` in this repo. Do not send the prompt.

```bash
curl -s -X POST http://localhost:8080/api/v1/usage \
  -H 'Content-Type: application/json' \
  -d '{
    "project": "invoice-bot",
    "provider": "openai",
    "model": "gpt-4o-mini",
    "promptTokens": 4200,
    "completionTokens": 180,
    "cachedPromptTokens": 0,
    "systemPromptTokens": 3600,
    "promptHash": "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
    "promptSimhash": "0000000000000001",
    "occurredAt": "2026-11-04T12:00:00Z",
    "requestId": "call-1001"
  }'
```

That call trips the huge-system-prompt rule and the low-cache-reuse rule. A second call with a simhash within Hamming distance 3, or the same `promptHash`, trips the near-duplicate rule.

```bash
curl -s 'http://localhost:8080/api/v1/digests/daily?date=2026-11-04'
curl -s -X POST 'http://localhost:8080/api/v1/digests/daily?date=2026-11-04'
curl -s http://localhost:8080/api/v1/alerts
curl -s http://localhost:8080/actuator/prometheus | grep guardian_
```

OpenAPI is served at `/openapi.yaml`.

## Rules

| Rule | Default | Waste estimate |
| --- | --- | --- |
| `HUGE_SYSTEM_PROMPT` | system prompt above 2000 tokens. Critical above 4000. | Input price of the tokens over the budget. Cached tokens use the cached price. |
| `NEAR_DUPLICATE` | Same `promptHash`, or simhash Hamming distance of 3 or less, against another call in the same project during the last 24 hours. The second occurrence alerts. | Full estimated cost of the repeated call. |
| `LOW_CACHE_REUSE` | Prompt of at least 1024 tokens with cache reuse under 50%. | Extra cost of the uncached shortfall versus the cached input price. |

Thresholds live under `guardian.rules` in `application.yml`.

Near-duplicate detection only works when the client sends `promptHash`, `promptSimhash`, or both. `PromptSimHash` normalizes whitespace and case, then hashes. The server compares the values it is given. It cannot recompute them.

## Pricing

Cost is computed on the server. Illustrative catalog defaults, not a live price feed:

| Model | Input / 1M | Cached input / 1M | Output / 1M |
| --- | --- | --- | --- |
| `gpt-4o-mini` | 0.15 | 0.075 | 0.60 |
| `gpt-4o` | 2.50 | 1.25 | 10.00 |
| `claude-sonnet` | 3.00 | 0.30 | 15.00 |
| `claude-haiku` | 0.80 | 0.08 | 4.00 |
| anything else | 1.00 | 0.50 | 3.00 |

Uncached prompt tokens are `promptTokens - cachedPromptTokens`. Match is case-insensitive. An unknown model is priced with the default row and `pricedWithDefault` is true. Override `guardian.pricing.models` to match the bill from your provider.

## Alerts

Every alert is logged. Two optional channels sit on top:

- `GUARDIAN_WEBHOOK_URL` receives a JSON body. Query strings are not stored in the outbox. Delivery is best-effort with a short timeout. Failure is recorded and does not roll back the ingest.
- `GUARDIAN_ALERT_EMAIL_TO` records an email in `notification_outbox` with status `RECORDED`. Nothing is sent over SMTP.

`GET /api/v1/notifications` lists those rows. `POST /api/v1/alerts/{id}/acknowledge` is idempotent.

## Metrics

Counters, tagged by model or rule, not by project:

- `guardian_usage_events_total`
- `guardian_usage_tokens_total` with `kind` of `prompt`, `completion`, or `cached`
- `guardian_usage_cost_usd_total`
- `guardian_alerts_total`
- `guardian_digests_total`

`/actuator/health`, `/actuator/info`, and `/actuator/prometheus` are exposed. The ingest API key does not cover the actuator. Keep the metrics port on a private network.

## Security

`GUARDIAN_INGEST_API_KEY` empty means `/api/**` is open, which is only appropriate locally. When it is set, clients send `X-Api-Key`. Copy `.env.example` to `.env` for local values. `.env` is gitignored. Do not put provider keys in this service. It never reads them.

## Tests

```bash
mvn -B verify
```

Unit tests cover pricing, the three rules, simhash, the webhook client, the email stub, and the digest schedule. `UsageApiTest` drives ingest, replay, alerts, digests, and Prometheus through MockMvc on H2.

## Docker

```bash
docker compose up --build
```

Compose starts PostgreSQL 16 and the app. The database password defaults to `guardian` for that local stack. Override it with `POSTGRES_PASSWORD`. Point the app at your own database with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.

## Configuration

| Variable | Purpose |
| --- | --- |
| `GUARDIAN_INGEST_API_KEY` | Shared key for `/api/**`. Blank disables the check. |
| `GUARDIAN_WEBHOOK_URL` | Alert and digest webhook. Blank disables it. |
| `GUARDIAN_ALERT_EMAIL_TO` | Recipient recorded by the email stub. |
| `GUARDIAN_ALERT_EMAIL_FROM` | From address written into the stub body. |
| `SPRING_DATASOURCE_URL` | JDBC URL. Default is in-memory H2. |
| `SPRING_DATASOURCE_USERNAME` | Database user. |
| `SPRING_DATASOURCE_PASSWORD` | Database password. |
| `SERVER_PORT` | HTTP port. Default `8080`. |

Digest crons default to 00:15 UTC daily and 00:30 UTC on Monday, and they summarize the previous completed period. Set `guardian.digest.scheduler-enabled` to `false` to turn the scheduler off. `POST /api/v1/digests/daily` and `POST /api/v1/digests/weekly` still store and notify on demand. `GET` on those paths is a live preview and does not notify.

## Layout

```
src/main/java/dev/hrutishaa/tokenspend
  ingest     usage API and idempotent ingest
  rules      waste rules
  pricing    catalog and cost estimate
  digest     live summaries, snapshots, scheduler
  notify     log, webhook, email stub
  metrics    Micrometer counters
  fingerprint  client helper for hash and simhash
```

Schema changes belong in a new Flyway version under `src/main/resources/db/migration`. Hibernate validates the mapping. It does not alter tables.
