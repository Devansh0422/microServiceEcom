# microServiceEcom

An e-commerce microservices application built with **Java 21**, **Spring Boot 4.0.8**, and **Spring Cloud 2025.1**, containerized with Docker Compose and paired with local observability stacks using **Prometheus**, **Loki**, **Grafana Alloy**, **Grafana**, and **Silo** (S3-compatible object storage).

## Architecture

### Core Services

| Service | Port | Database / Role |
| --- | --- | --- |
| `eureka` | `8761` | Service registry (Netflix Eureka Server) |
| `configserver` | `8888` | Centralized native config server (`classpath:/config`) |
| `user-service` | `8081` | MongoDB 7 (`user-db`, port `27017`, database `user_db`) |
| `product-service` | `8082` | MySQL 8.0 (`product-db`, host port `3307`, database `product_db`) |
| `order-service` | `8083` | MySQL 8.0 (`order-db`, host port `3308`, database `order_db`) |
| `rabbitmq` | `5672` / `15672` | Message broker & Management UI |

All three domain services write rolling logs to `./logs/` and expose Spring Boot Actuator endpoints (`management.endpoints.web.exposure.include=*`), including `/actuator/prometheus` via `micrometer-registry-prometheus`.

### Observability Stacks

The repository includes two standalone Compose setups (run **only one at a time**, as they share host ports `3000`, `3100`, `3101`, `9000`, `9001`, and `12345`):

- **`evaluate-prometheus/`** *(full stack — recommended)*: Prometheus + Grafana + Loki in **simple scalable mode** (`read`, `write`, `backend`) + Nginx gateway + Grafana Alloy + Silo + `flog`
- **`evaluate-loki/`** *(logs only)*: Grafana + Loki in **monolithic mode** (`-target=all`) + Nginx gateway + Grafana Alloy + Silo + `flog`

## Repository Structure

```text
.
├── configserver/             # Spring Cloud Config Server + service configs
├── eureka/                   # Eureka Discovery Server
├── user/                     # User microservice (MongoDB)
├── product/                  # Product microservice (MySQL)
├── order/                    # Order & Cart microservice (MySQL)
├── docker-compose.yml        # Application stack + databases + RabbitMQ
├── evaluate-prometheus/      # Prometheus + Loki (read/write/backend) + Alloy + Grafana + Silo
│   ├── docker-compose.yaml
│   ├── grafana/datasources/datasources.yml
│   ├── logging/alloy-local-config.yaml
│   ├── logging/loki-config.yaml
│   └── prometheus/prometheus.yml
├── evaluate-loki/            # Loki (monolithic) + Alloy + Grafana + Silo
│   ├── docker-compose.yaml
│   ├── alloy-local-config.yaml
│   └── loki-config.yaml
└── logs/                     # Rolling service logs (gitignored)
```

## Prerequisites

- [Docker](https://www.docker.com/) & Docker Compose v2
- Java 21 (only needed if running or building services outside Docker)

## Getting Started

### 1. Start the Microservices Stack

```bash
docker compose up -d --build
```

Verify the services are running:

- Eureka Dashboard: <http://localhost:8761>
- Config Server Health: <http://localhost:8888/actuator/health>
- RabbitMQ Management UI: <http://localhost:15672> (`guest` / `guest`)
- Prometheus Metrics Endpoints:
  - User Service: <http://localhost:8081/actuator/prometheus>
  - Product Service: <http://localhost:8082/actuator/prometheus>
  - Order Service: <http://localhost:8083/actuator/prometheus>

### 2. Start the Observability Stack (Prometheus + Loki + Grafana)

```bash
docker compose -f evaluate-prometheus/docker-compose.yaml up -d
```

Check readiness:

- Grafana: <http://localhost:3000> (pre-provisioned with **Prometheus** and **Loki** datasources)
- Prometheus: <http://localhost:9090> (`Targets` scrapes `user-service`, `product-service`, and `order-service` every `3s`)
- Loki Gateway: <http://localhost:3100> (requires header `X-Scope-OrgID: tenant1`)
- Loki Read readiness: <http://localhost:3101/ready>
- Loki Write readiness: <http://localhost:3102/ready>
- Grafana Alloy UI: <http://localhost:12345>
- Silo S3 API / Console: <http://localhost:9000> / <http://localhost:9001> (`loki` / `supersecret`)

> **Note:** On the first startup, `http://localhost:3102/ready` may briefly return `503` while the ingester finishes its startup wait period, then switch to `ready`.

Verify Loki log ingestion from the command line:

```bash
curl -H "X-Scope-OrgID: tenant1" http://localhost:3100/loki/api/v1/labels
```

Expected labels include `container`, `filename` (from `./logs/*.log` mounted read-only at `/logs-parent`), and `service_name`.

### Alternative: Loki Only (Monolithic Mode)

If you only want Loki without Prometheus:

```bash
docker compose -f evaluate-loki/docker-compose.yaml up -d
```

In monolithic mode (`-target=all`), both read and write run in a single container, so only <http://localhost:3101/ready> is exposed (port `3102` is not used).

## REST API Overview

| Service | Base / Path | Methods |
| --- | --- | --- |
| `user-service` (`8081`) | `/api/users`, `/api/users/{userId}` | `GET`, `POST`, `PUT /{id}` |
| `user-service` (`8081`) | `/message` | `GET` |
| `product-service` (`8082`) | `/api/products`, `/api/products/{id}`, `/api/products/search` | `GET`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| `product-service` (`8082`) | `/message` | `GET` |
| `order-service` (`8083`) | `/api/cart`, `/api/cart/items/{productId}` | `GET`, `POST`, `DELETE` |
| `order-service` (`8083`) | `/api/orders`, `/api/orders/{orderId}` | `POST`, `GET` |
| `order-service` (`8083`) | `/message` | `GET` |

## Useful Commands

Rebuild specific microservices after changing code or `pom.xml`:

```bash
docker compose up -d --build --no-deps user-service product-service order-service
```

Stop the stacks:

```bash
docker compose -f evaluate-prometheus/docker-compose.yaml down
docker compose down
```

*(Add `-v` to `docker compose down` only if you want to remove database and RabbitMQ volumes.)*

## Local-Dev Notes

- Credentials (`root`/`root`, `guest`/`guest`, `loki`/`supersecret`), anonymous Grafana Admin access, and `flog` are **for local development only** — do not deploy these Compose files as-is to production.
- Runtime data directories (`logs/`, `evaluate-loki/.data/`, `evaluate-prometheus/.data/`) and `.env` are excluded via `.gitignore`.
- `evaluate-prometheus` uses `pgsty/silo` as a drop-in S3-compatible object store for Loki (the container volume path `./.data/minio:/data` is kept for compatibility with `evaluate-loki`).
