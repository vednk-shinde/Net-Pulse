# NetPulse

[![CI](https://github.com/vednk-shinde/Net-Pulse/actions/workflows/ci.yml/badge.svg)](https://github.com/vednk-shinde/Net-Pulse/actions/workflows/ci.yml)
![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot 3.2](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F)
![License MIT](https://img.shields.io/badge/license-MIT-blue)

**Real-time distributed network monitoring and anomaly alerting platform.** Device telemetry is streamed through Kafka, evaluated for anomalies by a gRPC-backed detection service, cached in Redis, persisted in PostgreSQL, and pushed live to a dashboard over WebSocket. It is modeled on how a NOC monitoring pipeline is put together.

## Run it

```bash
docker compose up --build
```

That starts ZooKeeper, Kafka, Redis, PostgreSQL and all three services. A built-in simulator emits readings for 6 devices x 4 metrics every 2 seconds, with occasional spikes so alerts show up within a minute.

| What | Where |
|---|---|
| Live alerts (STOMP over WebSocket) | `ws://localhost:8083/ws`, subscribe to `/topic/alerts` |
| Recent alert history | `curl http://localhost:8083/api/alerts` |
| Anomaly service health | `curl http://localhost:8082/actuator/health` |
| Ingestion service health | `curl http://localhost:8081/actuator/health` |

## Architecture

```mermaid
flowchart LR
    SIM[Device Simulator] -->|JSON| K1[(Kafka<br/>device-metrics)]
    K1 --> ING[Ingestion Service :8081]
    ING -->|gRPC AnalyzeMetric| AD[Anomaly Detection Service :8082 / :9091]
    AD <-->|rolling window| R[(Redis)]
    AD -->|alert rows| PG[(PostgreSQL)]
    AD -->|AlertEvent| K2[(Kafka<br/>alerts)]
    K2 --> DASH[Alert & Dashboard Service :8083]
    DASH -->|WebSocket /topic/alerts| UI[Dashboard clients]
    DASH -->|REST /api/alerts| UI
```

```
DeviceSimulator -> Kafka(device-metrics) -> Ingestion --gRPC--> Anomaly Detection -> Redis / PostgreSQL
                                                                        |
                                                                  Kafka(alerts) -> Alert & Dashboard --WebSocket--> clients
```

| Service | Ports | Responsibility |
|---|---|---|
| `ingestion-service` | 8081 | Simulates and validates telemetry, publishes to Kafka, forwards each valid reading to anomaly detection over gRPC |
| `anomaly-detection-service` | 8082 HTTP, 9091 gRPC | Runs threshold plus sustained-breach rules, keeps a per-device rolling window in Redis, stores alerts in PostgreSQL, publishes alert events |
| `alert-dashboard-service` | 8083 | Consumes alerts, broadcasts over WebSocket, serves a bounded in-memory history over REST |

### Detection rules

| Metric | Warning | Critical | Direction |
|---|---|---|---|
| `CPU_LOAD` | >= 80 | >= 92 | higher is worse |
| `LATENCY_MS` | >= 120 | >= 250 | higher is worse |
| `PACKET_LOSS_PCT` | >= 3 | >= 7 | higher is worse |
| `THROUGHPUT_MBPS` | <= 150 | <= 50 | lower is worse |

A **critical** breach alerts immediately. A **warning** only alerts once the last 3 readings in the Redis window all breach, so one noisy sample does not page anyone.

## Why these tools

| Choice | Reason |
|---|---|
| **Kafka** | Telemetry is high-rate and bursty. A durable, partitioned log decouples producers from analysis and keys per device, so one device's readings stay ordered. |
| **gRPC + Protobuf** | Ingestion needs a synchronous verdict per reading. A typed contract (`proto/telemetry.proto`) shared by both services gives a small binary payload and compile-time safety. |
| **Redis** | The sustained-breach rule needs the last N readings per device on every evaluation. A capped, TTL'd list answers that in memory without hitting PostgreSQL. |
| **PostgreSQL** | Alerts are the durable record of what happened and when, queryable later. |
| **WebSocket (STOMP)** | Operators need alerts pushed the moment they fire, not polled. |
| **Separate services** | Ingestion, detection and delivery scale on different axes, and a slow dashboard cannot back-pressure detection because Kafka sits between them. |

## Tests

```bash
mvn verify        # builds and tests all three modules, JaCoCo reports in each module's target/site/jacoco
```

Unit tests (JUnit 5 + Mockito) cover the detection engine across every metric and severity, the Redis window cache, the gRPC service, Kafka producer/consumer logic, and the dashboard store/broadcaster. Generated protobuf classes and `*Application` entry points are excluded from coverage. JaCoCo instruction coverage on the current code: ingestion 92%, anomaly detection 97%, dashboard 74%.

CI (`.github/workflows/ci.yml`) runs each module's `mvn verify` as a matrix job, uploads the JaCoCo reports, and then builds every Docker image with `docker compose build`.

## Repository layout

```
.
├── .github/workflows/ci.yml        CI: matrix test + coverage, compose build
├── docker-compose.yml              Kafka, Redis, PostgreSQL + the 3 services (with healthchecks)
├── pom.xml                         Aggregator, `mvn verify` builds everything
├── proto/telemetry.proto           gRPC contract between ingestion and detection
├── ingestion-service/              Simulator, Kafka producer/consumer, gRPC client
├── anomaly-detection-service/      Rules engine, Redis cache, JPA alerts, gRPC server, alert publisher
├── alert-dashboard-service/        Kafka consumer, STOMP broadcaster, REST history
├── k8s/                            Deployment + Service per microservice, shared ConfigMap
└── docs/                           Design write-up (.docx)
```

## Kubernetes

Starter manifests live in `k8s/` (Deployment and Service per microservice plus a shared ConfigMap). They assume Kafka, Redis and PostgreSQL are provided separately.

## Limitations

- Telemetry is simulated; there is no SNMP or NetFlow collector.
- Alert history on the dashboard service is an in-memory ring buffer (last 200); PostgreSQL holds the full record.
- Single-broker Kafka and no authentication are for local demonstration only.

## License

MIT
