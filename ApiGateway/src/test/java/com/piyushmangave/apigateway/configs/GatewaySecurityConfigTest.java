package com.piyushmangave.apigateway.configs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.config.EnableWebFlux;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        GatewaySecurityConfigTest.TestWebFluxConfig.class,
        SecurityConfig.class,
        GatewaySecurityConfigTest.TestController.class
})
public class GatewaySecurityConfigTest {

    @org.springframework.beans.factory.annotation.Autowired
    private ApplicationContext applicationContext;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        webTestClient = WebTestClient.bindToApplicationContext(applicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldAllowPublicLoginRouteWithoutAuthentication() {
        webTestClient.post()
                .uri("/api/users/auth/login")
                .exchange()
                .expectStatus()
                .isOk();
    }

    @Test
    void shouldRejectProtectedRouteWithoutAuthentication() {
        webTestClient.get()
                .uri("/api/cart")
                .exchange()
                .expectStatus()
                .isUnauthorized();
    }

    @Test
    void shouldAllowProtectedRouteWithValidJwt() {
        webTestClient.mutateWith(SecurityMockServerConfigurers.mockJwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                        .jwt(jwt -> jwt.claim("roles", java.util.List.of("ROLE_USER"))
                                .claim("user_id", 1L)
                                .claim("email", "user@example.com")))
                .get()
                .uri("/api/cart")
                .exchange()
                .expectStatus()
                .isOk();
    }

    @Configuration
    @EnableWebFlux
    @EnableWebFluxSecurity
    static class TestWebFluxConfig {
        @Bean
        ReactiveJwtDecoder reactiveJwtDecoder() {
            return token -> reactor.core.publisher.Mono.error(new RuntimeException("Decoder should not be used directly in these tests"));
        }
    }

    @RestController
    static class TestController {

        @PostMapping("/api/users/auth/login")
        public ResponseEntity<String> login() {
            return ResponseEntity.ok("ok");
        }

        @GetMapping("/api/cart")
        public ResponseEntity<String> cart() {
            return ResponseEntity.ok("ok");
        }
    }
}
