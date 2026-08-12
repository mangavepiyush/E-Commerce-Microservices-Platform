package com.piyushmangave.apigateway.configs;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRouteConfiguration {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service-auth-route", route -> route
                        .path("/api/users/**")
                        .filters(filter -> filter.rewritePath("/api/users/(?<segment>.*)", "/${segment}"))
                        .uri("lb://userService"))
                .route("user-service-oauth-route", route -> route
                        .path("/oauth2/**")
                        .uri("lb://userService"))
                .route("user-service-jwks-route", route -> route
                        .path("/.well-known/**")
                        .uri("lb://userService"))
                .route("user-service-login-route", route -> route
                        .path("/login", "/login/**")
                        .uri("lb://userService"))
                .route("product-service-route", route -> route
                        .path("/api/products/**")
                        .filters(filter -> filter.stripPrefix(1))
                        .uri("lb://backendproject"))
                .route("search-service-route", route -> route
                        .path("/api/search/**")
                        .filters(filter -> filter.stripPrefix(1))
                        .uri("lb://backendproject"))
                .route("cart-service-route", route -> route
                        .path("/api/cart/**")
                        .filters(filter -> filter.stripPrefix(1))
                        .uri("lb://cartService"))
                .route("order-service-route", route -> route
                        .path("/api/orders/**")
                        .filters(filter -> filter.stripPrefix(1))
                        .uri("lb://orderService"))
                .route("inventory-service-route", route -> route
                        .path("/api/inventory/**")
                        .filters(filter -> filter.stripPrefix(1))
                        .uri("lb://inventoryService"))
                .route("razorpay-webhook-route", route -> route
                        .path("/razorpay/webhook", "/razorpay/webhook/**")
                        .uri("lb://paymentservice"))
                .build();
    }
}
