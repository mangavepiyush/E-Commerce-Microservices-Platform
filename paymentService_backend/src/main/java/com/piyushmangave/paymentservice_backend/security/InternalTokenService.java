package com.piyushmangave.paymentservice_backend.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

@Service
public class InternalTokenService {

    private final String jwtSecret;

    public InternalTokenService(@org.springframework.beans.factory.annotation.Value("${JWT_SECRET}") String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public String generateInternalAdminToken() {
        try {
            JWSSigner signer = new MACSigner(jwtSecret.getBytes(StandardCharsets.UTF_8));
            JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                    .claim("user_id", 0L)
                    .claim("roles", List.of("ROLE_ADMIN"))
                    .claim("email", "internal-payment-service@scaler.local")
                    .issueTime(new Date())
                    .expirationTime(new Date(System.currentTimeMillis() + 3600 * 1000))
                    .build();

            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claimsSet);
            signedJWT.sign(signer);

            return "Bearer " + signedJWT.serialize();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate internal admin JWT: " + e.getMessage(), e);
        }
    }
}
