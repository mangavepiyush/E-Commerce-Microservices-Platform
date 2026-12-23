package com.piyushmangave.apigateway.configs;

import org.junit.jupiter.api.Test;
import org.springframework.boot.webflux.autoconfigure.WebFluxProperties;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.handler.predicate.PathRoutePredicateFactory;
import org.springframework.cloud.gateway.filter.factory.RewritePathGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.StripPrefixGatewayFilterFactory;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.support.StaticApplicationContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class GatewayRouteConfigurationTest {

    @Test
    void shouldRegisterExpectedRoutes() {
        GatewayRouteConfiguration configuration = new GatewayRouteConfiguration();
        StaticApplicationContext applicationContext = new StaticApplicationContext();
        applicationContext.getBeanFactory().registerSingleton("webFluxProperties", new WebFluxProperties());
        applicationContext.getBeanFactory().registerSingleton("pathRoutePredicateFactory",
                new PathRoutePredicateFactory(applicationContext.getBean(WebFluxProperties.class)));
        applicationContext.getBeanFactory().registerSingleton("rewritePathGatewayFilterFactory",
                new RewritePathGatewayFilterFactory());
        applicationContext.getBeanFactory().registerSingleton("stripPrefixGatewayFilterFactory",
                new StripPrefixGatewayFilterFactory());

        RouteLocatorBuilder builder = new RouteLocatorBuilder(applicationContext);
        RouteLocator routeLocator = configuration.customRouteLocator(builder);

        List<Route> routes = routeLocator.getRoutes().collectList().block();

        assertNotNull(routes);
        assertEquals(10, routes.size());
        assertEquals("lb://paymentservice", getRouteUri(routes, "razorpay-webhook-route"));
        assertEquals("lb://userService", getRouteUri(routes, "user-service-auth-route"));
        assertEquals("lb://userService", getRouteUri(routes, "user-service-oauth-route"));
        assertEquals("lb://userService", getRouteUri(routes, "user-service-jwks-route"));
        assertEquals("lb://userService", getRouteUri(routes, "user-service-login-route"));
        assertEquals("lb://backendproject", getRouteUri(routes, "product-service-route"));
        assertEquals("lb://backendproject", getRouteUri(routes, "search-service-route"));
        assertEquals("lb://cartService", getRouteUri(routes, "cart-service-route"));
        assertEquals("lb://orderService", getRouteUri(routes, "order-service-route"));
        assertEquals("lb://inventoryService", getRouteUri(routes, "inventory-service-route"));
    }

    private String getRouteUri(List<Route> routes, String routeId) {
        return routes.stream()
                .filter(route -> route.getId().equals(routeId))
                .findFirst()
                .orElseThrow()
                .getUri()
                .toString();
    }
}
