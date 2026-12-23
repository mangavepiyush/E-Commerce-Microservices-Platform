# Spring Boot Distributed E-Commerce Microservices Platform

An event-driven e-commerce platform built with **Spring Boot**, **Spring Cloud**, **MySQL**, **Redis**, and **Apache Kafka**.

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
| `orderService` | `8083` | `ORDERSERVICE` | Order state machine lifecycle (`PAYMENT_PENDING` to `CONFIRMED` / `FAILED`) | MySQL (`orderservice`), Kafka Producer |
| `paymentService_backend` | `8084` | `PAYMENTSERVICE` | Payment link generation, Razorpay webhook signature validation, event ID tracking | MySQL (`paymentservice`), Kafka Producer |
| `emailService` | `8085` | `EMAILSERVICE` | Async notification delivery for order status changes | Kafka Consumer |
| `ApiGateway` | `8079` | `APIGATEWAY` | Centralized routing, CORS, JWT security filter | Eureka Client |

---

## Build and focused tests

Use JDK 26 and Maven 3.9.x from the repository root. The product service and [central configuration](configServer/config-repo) are included in this repository.

```sh
mvn -DskipTests test-compile
mvn "-Dtest=*Test" "-Dsurefire.failIfNoSpecifiedTests=false" "-Dspring.config.name=isolated-mvc" "-Dspring.cloud.config.enabled=false" test
```

The second command runs unit and MVC tests without external configuration. Application context suites ending in `Tests` require isolated infrastructure. Database test profiles use TEST_DB_USERNAME and TEST_DB_PASSWORD. User service client registration is opt-in via SEED_CLIENT_SECRET.

## Local setup

1. Start MySQL on 3306 and Redis on 6379. Create empty databases named `userservice`, `productservice`, `inventoryservice`, `orderservice` and `paymentservice`. Use disposable databases because services run migrations and schema updates.
2. Start Kafka with `docker compose -f Kafka/docker-compose.yml up -d`. Clients connect on port 9020.
3. Supply environment variables in the service processes or IDE run configurations. Keep local values out of Git.
4. Start Eureka with `mvn -f serviceDiscovery/pom.xml spring-boot:run`. In a second terminal run `mvn -f configServer/pom.xml spring-boot:run`. Start the business services and then the gateway using the same command with each service directory from the table.
5. Check [Eureka](http://localhost:8761) for registrations. Sign in and create a product and matching inventory with an administrator account before checkout.

| Variables | Purpose |
|---|---|
| DB_USERNAME, DB_PASSWORD | MySQL access for database-backed services |
| JWT_SECRET | Same randomly generated 32-byte UTF-8 secret across user, gateway, catalog, cart, inventory, order and payment processes |
| SECURITY_USER_PASSWORD, OIDC_CLIENT_SECRET | User service credentials. Include the Spring Security encoder prefix in the encoded OIDC secret |
| FROM_EMAIL_ID, FROM_EMAIL_PASSWORD | Sender for user and email services, app password for mail delivery |
| RAZORPAY_API_KEY, RAZORPAY_API_SECRET, RAZORPAY_WEBHOOK_SECRET | Payment test credentials. Use nonempty local placeholders for simulation |
| PAYMENT_SIMULATION_ENABLED | Defaults to false. Set to true only for isolated local demos |

Payment loads `paymentservice.properties`. The directory-name variant is retained for compatibility. Email reads its packaged configuration directly.

## Checkout walkthrough

1. Cart sends items to Orders. Orders retrieves current prices from the catalog and reserves stock under database row locks.
2. Orders requests a payment link. On failure it attempts to release stock and the cart keeps its items. A valid link and PAYMENT_PENDING response allow the cart to clear.
3. Payments reports the result to Orders. Orders confirms or releases stock and publishes status changes to Kafka for email delivery.

Simulation returns a placeholder link without contacting Razorpay. Send a local POST to `http://localhost:8084/razorpay/simulate/success/{orderId}` or the corresponding `failure` path for a test order. Keep these endpoints private and use test mailboxes.

### Checkout guarantees and upgrade notes

- A stock conflict returns HTTP 409 through the gateway. Checkout retains the cart, attempts to release earlier reservations and creates no pending order or payment link.
- Prices and totals use decimal rupees. The provider boundary uses integer paise. For example, 100 units at ₹19.99 total ₹1,999.00 or 199900 paise.
- A payment link creates one pending payment with its expected amount. Subscribe to signed `payment_link.paid`, `payment_link.cancelled` and `payment_link.expired` events. For a paid link both the link amount and amount paid must match. Other event types, including raw capture events, are ignored. Simulation uses the stored amount and cannot be triggered with a placeholder webhook signature.
- Deploy the services together. Payment callbacks to Orders require the `X-Payment-Amount-INR` header. Complete or reconcile outstanding links created by the old version before switching because they lack pending payment records.
- Back up existing databases before upgrading. Flyway changes product prices, order totals, item prices and payment amounts to DECIMAL(19,2). Review old records for rounding and incorrect simulated amounts. Resolve duplicate payment rows before the unique order constraint is applied. The migrations do not infer or correct historical payments.

Check for duplicate rows in the payment database before upgrading.

```sql
SELECT order_id, COUNT(*) FROM payments GROUP BY order_id HAVING COUNT(*) > 1;
```

## Limitations

This is a development project. Catalog search and some write operations are incomplete. Stock release retries, concurrent cart edits, webhook reconciliation and event delivery across database commits need further work. The focused tests do not verify a live checkout.
