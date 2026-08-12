# Spring Boot Distributed E-Commerce Microservices Platform

A production-grade, event-driven e-commerce platform built with **Spring Boot**, **Spring Cloud**, **MySQL**, **Redis**, and **Apache Kafka**.

---

## Architecture Overview

The system consists of **10 specialized microservices** communicating via Eureka Service Discovery, Spring Cloud Config, REST APIs, and Kafka event streams.

```
                         [ API Gateway (8079) ]
                                   │
      ┌──────────────┬─────────────┼──────────────┬──────────────┬──────────────┐
      ▼              ▼             ▼              ▼              ▼              ▼
[userService] [backendproject] [cartService] [inventoryService] [orderService] [paymentservice]
   (9090)         (8080)        (8081)          (8082)         (8083)         (8084)
      │                            │               │              │              │
   MySQL                         Redis           MySQL          MySQL          MySQL
(userservice)                               (inventory)        (orders)      (payments)
                                                                  │              │
                                                                  └──────┬───────┘
                                                                         ▼
                                                                  [ Apache Kafka ]
                                                                         │
                                                                         ▼
                                                                 [emailService]
                                                                     (8085)
```

### Microservice Directory

| Service Directory | Port | Eureka Service ID | Responsibilities | Datastore / Messaging |
|---|---|---|---|---|
| `serviceDiscovery` | `8761` | - | Netflix Eureka Service Registry | In-Memory Registry |
| `configServer` | `8888` | `CONFIGSERVER` | Centralized Spring Cloud Config Server | Native file repo (`config-repo`) |
| `userService` | `9090` | `USERSERVICE` | User identity, session management, OAuth2 Authorization Server | MySQL (`userservice`), Redis |
| `backendproject` | `8080` | `BACKENDPROJECT` | Product catalog management & Redis caching | MySQL (`productservice`), Redis |
| `cartService` | `8081` | `CARTSERVICE` | Redis-backed shopping cart management & checkout orchestration | Redis |
| `inventoryService` | `8082` | `INVENTORYSERVICE` | Stock allocation, reservation logging, and inventory finalization | MySQL (`inventoryservice`) |
| `orderService` | `8083` | `ORDERSERVICE` | Order state machine lifecycle (`PENDING` $\rightarrow$ `CONFIRMED` / `FAILED`) | MySQL (`orderservice`), Kafka Producer |
| `paymentService_backend` | `8084` | `PAYMENTSERVICE` | Payment link generation, Razorpay webhook signature validation, webhook idempotency | MySQL (`paymentservice`), Kafka Producer |
| `emailService` | `8085` | `EMAILSERVICE` | Async notification delivery for order status changes | Kafka Consumer |
| `ApiGateway` | `8079` | `APIGATEWAY` | Centralized routing, CORS, JWT security filter, rate limiting | Eureka Client |

---

## Prerequisites

- **Java**: JDK 21+ or JDK 26
- **Build Tool**: Apache Maven 3.9+
- **Databases**:
  - MySQL 8.0+ running on port `3306` (`root` / `root2005`)
  - Redis Server running on port `6379`
- **Message Broker**: Apache Kafka running on port `9020` / `9021`

---

## Configuration & Environment Setup

All active microservices load external configurations from `configServer` (`http://localhost:8888`), which reads configuration properties from `configServer/config-repo/`.

### Required Database Schemas
Ensure MySQL databases exist or enable automatic database creation:
- `userservice`
- `productservice`
- `inventoryservice`
- `orderservice`
- `paymentservice`

Flyway database migrations run automatically on startup for schema versioning (`inventoryService`, `paymentService_backend`).

---

## Building and Running

### 1. Build All Services
```bash
# Build root parent / modules
mvn clean install -DskipTests
```

### 2. Startup Order
To ensure proper service registration and config loading, start services in the following order:

1. **Service Discovery**: `mvn spring-boot:run -f serviceDiscovery/pom.xml` (Port 8761)
2. **Config Server**: `mvn spring-boot:run -f configServer/pom.xml` (Port 8888)
3. **Core Services**:
   - `userService` (Port 9090)
   - `backendproject` (Port 8080)
   - `cartService` (Port 8081)
   - `inventoryService` (Port 8082)
   - `orderService` (Port 8083)
   - `paymentService_backend` (Port 8084)
   - `emailService` (Port 8085)
4. **API Gateway**: `mvn spring-boot:run -f ApiGateway/pom.xml` (Port 8079)

---

## Security Architecture

1. **Dual JWT Authentication**:
   - Custom Auth (`/auth/**`): HS256 JWT tokens with user claims (`user_id`, `email`, `roles`).
   - OAuth2 Server (`/oauth2/**`): RS256 OAuth2 Tokens via Spring Authorization Server.
2. **Internal Service Security**:
   - Injected internal `ROLE_ADMIN` HS256 tokens for REST communications between `paymentService_backend` and `orderService`.
3. **Razorpay Webhook Protection**:
   - Public webhook endpoint `/razorpay/webhook` exposed on API Gateway (`8079`).
   - HMAC-SHA256 signature verification via `X-Razorpay-Signature`.
   - Simulation endpoints (`/razorpay/simulate/**`) strictly blocked at API Gateway and conditional on property `payment.gateway.simulation-enabled=true`.

---

## E2E Test Suite

To run the automated integration test suite covering authentication, product catalog, cart operations, checkout, payment simulation, webhook idempotency, failure scenarios, and gateway route protection:

```powershell
powershell.exe -ExecutionPolicy Bypass -File run_e2e_tests.ps1
```

---

## Repository Structure

```
Scaler/
├── ApiGateway/                # Spring Cloud Gateway Service
├── backendproject/            # Product Service
├── cartService/               # Cart Service
├── configServer/              # Centralized Configuration Server
│   └── config-repo/           # External service configuration properties
├── emailService/              # Notification Service
├── inventoryService/          # Stock Management Service
├── orderService/              # Order Processing Service
├── paymentService_backend/    # Payment Gateway Service
├── serviceDiscovery/          # Eureka Server
├── userService/               # Identity & Auth Service
├── run_e2e_tests.ps1          # E2E Test Automation Script
├── .gitignore                 # Root Git Ignore rules
└── README.md                  # Project Documentation
```
