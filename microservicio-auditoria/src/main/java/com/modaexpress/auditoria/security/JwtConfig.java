package com.modaexpress.auditoria.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;
import java.util.List;
import java.util.Set;

@Configuration
public class JwtConfig {

    @Value("${auditoria.jwt.secret}")
    private String secret;

    @Bean
    public JwtDecoder jwtDecoder() {

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                "Debe configurar la variable JWT_SECRET"
            );
        }

        byte[] keyBytes = Base64.getDecoder().decode(secret);

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                "La clave JWT debe tener al menos 256 bits"
            );
        }

        MacAlgorithm algoritmo;
        String algoritmoJava;

        if (keyBytes.length >= 64) {
            algoritmo = MacAlgorithm.HS512;
            algoritmoJava = "HmacSHA512";
        } else if (keyBytes.length >= 48) {
            algoritmo = MacAlgorithm.HS384;
            algoritmoJava = "HmacSHA384";
        } else {
            algoritmo = MacAlgorithm.HS256;
            algoritmoJava = "HmacSHA256";
        }

        SecretKey key = new SecretKeySpec(
            keyBytes,
            algoritmoJava
        );

        NimbusJwtDecoder decoder =
            NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(algoritmo)
                .build();

        OAuth2TokenValidator<Jwt> validadorAccess = jwt -> {

            String tipo = jwt.getClaimAsString("tipo");

            // Acepta tokens con tipo="access" o tokens estándar del backend que no incluyan el claim "tipo"
            if ((tipo != null && !"access".equalsIgnoreCase(tipo))
                    || jwt.getExpiresAt() == null
                    || jwt.getSubject() == null
                    || jwt.getSubject().isBlank()) {

                return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error(
                        "invalid_token",
                        "Token de acceso invalido",
                        null
                    )
                );
            }

            return OAuth2TokenValidatorResult.success();
        };

        decoder.setJwtValidator(
            new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(),
                validadorAccess
            )
        );

        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            String rawRol = jwt.getClaimAsString("rol");
            if (rawRol == null || rawRol.isBlank()) {
                rawRol = jwt.getClaimAsString("role");
            }

            if (rawRol != null && !rawRol.isBlank()) {
                String rolNormalizado = rawRol.trim().toUpperCase();
                if (!rolNormalizado.startsWith("ROLE_")) {
                    rolNormalizado = "ROLE_" + rolNormalizado;
                }

                if (Set.of(
                        "ROLE_ADMIN",
                        "ROLE_CLIENTE",
                        "ROLE_VENDEDOR"
                    ).contains(rolNormalizado)) {

                    return List.of(
                        new SimpleGrantedAuthority(rolNormalizado)
                    );
                }
            }

            return List.of();
        });

        converter.setPrincipalClaimName("sub");

        return converter;
    }
}