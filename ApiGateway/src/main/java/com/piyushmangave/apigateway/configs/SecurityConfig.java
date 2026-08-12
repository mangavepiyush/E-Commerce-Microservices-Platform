package com.piyushmangave.apigateway.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtGrantedAuthoritiesConverterAdapter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(auth -> auth
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers(HttpMethod.POST, "/api/users/auth/sign_up", "/api/users/auth/login").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/users/auth/validate").permitAll()
                        .pathMatchers("/oauth2/**", "/.well-known/**", "/login", "/login/**", "/razorpay/webhook", "/razorpay/webhook/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/products/**", "/api/search/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/products/**")
                        .hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/products/**")
                        .hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/products/**")
                        .hasRole("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/cart/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/cart/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/api/cart/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/cart/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/orders/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/orders/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/inventory/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/inventory/reservations/**")
                        .hasAnyRole("USER", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/inventory/**")
                        .hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/api/inventory/**")
                        .hasRole("ADMIN")
                        .pathMatchers("/api/users/**").authenticated()
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                );

        return http.build();
    }

    @Bean
    public ReactiveJwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter rolesConverter =
                new JwtGrantedAuthoritiesConverter();

        rolesConverter.setAuthoritiesClaimName("roles");
        rolesConverter.setAuthorityPrefix("");

        ReactiveJwtAuthenticationConverter jwtConverter =
                new ReactiveJwtAuthenticationConverter();

        jwtConverter.setJwtGrantedAuthoritiesConverter(
                new ReactiveJwtGrantedAuthoritiesConverterAdapter(rolesConverter)
        );

        return jwtConverter;
    }
}
