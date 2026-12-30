package com.busra.petshop.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
public class ApiTokenAyar {

    @Bean
    SecretKey apiJwtSecretKey(@Value("${petshop.security.jwt-secret}") String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET en az 32 UTF-8 byte olmalıdır.");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey apiJwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(apiJwtSecretKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey apiJwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(apiJwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }
}
