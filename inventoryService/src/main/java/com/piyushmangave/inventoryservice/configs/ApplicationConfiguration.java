package com.piyushmangave.inventoryservice.configs;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@Configuration
public class ApplicationConfiguration {

    @Bean
    @org.springframework.context.annotation.Primary
    public JwtDecoder jwtDecoder(@org.springframework.beans.factory.annotation.Value("${JWT_SECRET}") String jwtSecret) {
        javax.crypto.SecretKey secretKey = new javax.crypto.spec.SecretKeySpec(
                jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256");
        JwtDecoder hs256Decoder = NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256)
                .build();
        JwtDecoder rs256Decoder = NimbusJwtDecoder.withJwkSetUri("http://localhost:9090/oauth2/jwks").build();

        return token -> {
            try {
                com.nimbusds.jwt.SignedJWT signedJWT = com.nimbusds.jwt.SignedJWT.parse(token);
                if (com.nimbusds.jose.JWSAlgorithm.HS256.equals(signedJWT.getHeader().getAlgorithm())) {
                    return hs256Decoder.decode(token);
                } else {
                    return rs256Decoder.decode(token);
                }
            } catch (Exception e) {
                return hs256Decoder.decode(token);
            }
        };
    }
}
