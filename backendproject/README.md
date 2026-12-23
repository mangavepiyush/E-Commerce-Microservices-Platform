# Product catalog

This Spring Boot service registers as `backendproject`. Cart and order use `GET /products/{id}`. The gateway exposes that endpoint at `/api/products/{id}`.

## Local setup

Use JDK 26 and Maven 3.9.x. Start the platform's Config Server at localhost port 8888 and Eureka at port 8761. Supply the service settings through the Config Server's `backendproject.properties` or environment variables. Use MySQL with a database named `productservice` because the Flyway scripts refer to that schema directly. Configure Redis for cached reads.

| Environment variable | Value |
| --- | --- |
| SERVER_PORT | Defaults to 8080 |
| SPRING_DATASOURCE_URL | jdbc:mysql://localhost:3306/productservice |
| DB_USERNAME | Local database user for the supplied Config Server properties |
| DB_PASSWORD | Local database password for the supplied Config Server properties |
| SPRING_DATA_REDIS_HOST | localhost |
| SPRING_DATA_REDIS_PORT | 6379 |
| JWT_SECRET | The same raw UTF-8 HS256 secret used by the issuer and gateway, at least 32 bytes |

Keep credentials outside Git. Rotate previously published keys across all signers and verifiers together. The RS256 decoder uses the user service at `http://localhost:9090/oauth2/jwks`.

Run `mvn spring-boot:run` from this folder after configuring the dependencies. For an isolated MVC check without the Config Server, run

```powershell
mvn "-Dspring.config.name=isolated-mvc" "-Dspring.cloud.config.enabled=false" "-Dtest=ProductControllerMvcTest" test
```

The MVC tests use mocked dependencies. They do not exercise real authentication, MySQL, Redis or checkout. Search filters, sorting, replacement and deletion are unfinished. Product prices must be positive with at most two decimal places. Partial updates invalidate the product's entry in the versioned Redis cache.
